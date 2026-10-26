## Context

当前实时通道已经推送 `event` 和 `snapshot`，但协议缺少序号，客户端也没有动画队列：

- 事件直接触发 Three.js 动画，密集事件会互相打断。
- 断线重连只重新订阅，没有明确的快照基准。
- 没有丢包检测；WebSocket 发送缓冲满时可能丢事件。
- Gateway 只做了转发，但没有表达“事件的顺序和快照的基准”。

目标边界：后端只表达“设备发生了什么、现在什么状态”，动画时长、缓动、插值全部由前端决定。

## Goals / Non-Goals

**Goals:**

- 每设备单调 `seq`，事件和快照都可比较。
- 前端串行动画队列；快照可重置队列。
- 丢包/积压可检测并可校准。
- 重连后以快照为基准，不重放旧动画。
- Gateway 保持只做订阅/协议转发，不写业务逻辑。

**Non-Goals:**

- 不在后端计算动画时长或插值。
- 不引入消息中间件或持久化事件流。
- 不改变设备事件字段、HTTP 查询接口或任务调度。
- 不修改测试；测试按当前约定延后。

## Decisions

### 决策 1：统一报文信封

所有出站报文增加 `seq`：

```json
{
  "type": "event",
  "event": "DRUM_ROTATED",
  "deviceId": "1",
  "seq": "42",
  "ts": "1760000000000",
  "payload": {}
}
```

```json
{
  "type": "snapshot",
  "deviceId": "1",
  "seq": "42",
  "ts": "1760000000000",
  "payload": {}
}
```

- `seq` 按 `deviceId` 单调递增，字符串序列化（沿用 Long → String）。
- `snapshot.seq` 表示该状态包含的最新事件序号。
- `error` 不参与序号。
- **理由**：客户端可以判断重复、缺口和快照新旧。

### 决策 2：服务端生成序号

- `DeviceEventStreamPublisher` 为每个设备维护 `AtomicLong`。
- 事件发送前分配 `seq`；`DeviceStreamSender.broadcastEvent(deviceId, seq, mapped)`。
- `snapshot` 使用当前设备 `seq`；订阅成功时发送带 seq 的快照。
- 增加 `resync` 入站动作：客户端发现缺口时请求最新快照；Gateway 只查状态并转发，不做业务。
- **理由**：序号必须在 Gateway/发布侧统一生成，客户端不能计算。

### 决策 3：有界出站队列与降级

- `DeviceSubscriptionRegistry`/Sender 为每个会话增加有界队列（建议 256 条）。
- 队列满时丢弃最旧的事件，保留最新状态；不关闭会话。
- 丢弃会导致 `seq` 缺口，客户端通过 `seq` 发现并请求 `resync`。
- `snapshot` 优先于积压事件；必要时清空事件队列，只发最新快照。
- **理由**：动画永远追不上高频硬件事件时，正确做法是校准到最新状态，而不是无限积压。

### 决策 4：客户端序号与快照状态

`DeviceStreamClient` 增加：

- `lastSeq`：最后处理的 seq。
- `awaitingSnapshot`：订阅/重连后等待快照。
- `onGap`：检测到 `seq > lastSeq + 1` 时触发 `resync`。
- 收到 `seq <= lastSeq` 的重复/旧事件直接丢弃。
- 收到 `snapshot` 时：
  - 若 `snapshot.seq < lastSeq`，视为旧快照，忽略。
  - 否则应用快照、重置 `lastSeq = snapshot.seq`、清空动画队列。
- 重连时重置 `lastSeq` 和队列，重新订阅并等待快照。

### 决策 5：前端串行动画队列

- 新增 `DeviceAnimationQueue`（composable 或 class）：
  - 每条事件生成一个动画任务，串行执行。
  - 当前动画完成后再播放下一条。
  - 快照可取消队列并立即重置模型。
  - 队列超过阈值（建议 20）时，丢弃中间事件，等待/请求快照后直接校准。
- 动画时长、缓动、插值由前端 `useDrumAnimation` 决定，后端 payload 不包含动画参数。
- 快照校准是“状态重置”，不是“补间所有丢失事件”。
- **理由**：保证视觉顺序，同时避免事件频率高于动画速度时无限滞后。

### 决策 6：Gateway 只做协议转发

- `DeviceWebSocketHandler` 只处理 subscribe/unsubscribe/resync。
- `DeviceEventStreamPublisher` 只做事件映射、设备解析、序号分配和 dirty 快照合并。
- `DeviceStreamSender` 只做序列化和发送。
- 不引入动画队列、任务状态或业务规则到 Gateway。

## Risks / Trade-offs

- **[协议字段增加]** → `seq` 是新增字段，旧客户端可忽略；但客户端必须升级才能正确处理缺口。
- **[丢弃事件]** → 依赖 `seq` + `resync` 校准；不能保证每帧都播放。
- **[快照是状态而非事件]** → 快照只重置当前状态，不重放历史动作。
- **[队列阈值]** → 阈值需要按动画时长调优；先固定 20，后续可配置。
- **[多设备扩展]** → 当前单设备订阅；seq 已按 deviceId 隔离，后续可扩展。

## Migration Plan

1. `DeviceStreamMessage` 增加 `seq`。
2. `DeviceEventStreamPublisher`/`DeviceStreamSender` 分配并传递 seq。
3. `DeviceWebSocketHandler` 增加 `resync`。
4. `DeviceSubscriptionRegistry`/Sender 增加有界队列和丢弃策略。
5. `DeviceStreamClient` 增加 seq、缺口检测、快照校准。
6. `useDrumAnimation` 增加动画队列和快照重置。
7. 回滚：移除 `seq`/`resync`/队列，恢复即时 applyEvent。

## Open Questions

- `resync` 是否应返回当前 seq 的 snapshot，还是发送一条独立 `resync_required` 控制消息？当前选择直接 snapshot。
- 队列阈值 20 是否适合所有动画？后续可按设备型号配置。
