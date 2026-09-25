## Context

- three-drum 页面状态刷新现状：`index.vue` 用 `setInterval` 每 2 秒在页面可见时调用 `queryDeviceStatusApi`（`query/status`），每次请求走 `DeviceStatusQueryService` 读 `device` 表 + 4 张台账视图。
- 后端状态变化是事件驱动的：领域事件（转筒/机械手/光盘/光驱/盘匣/设备锁）经 Guava `EventBus` 广播，`infrastructure/listener/*ViewListener` 投影读模型；Saga（`AbstractTransferSaga`、`BurnManager`）在事件间推进命令。
- 约束：Redis 已移除（无广播中间件，单后端实例）；前端尽量不新增 npm 依赖；现有 HTTP 控制/查询接口保持兼容；写接口仍统一 POST + `@RequestBody`。
- 分层约定：`trigger` = HTTP 接口适配器；`infrastructure` = 出站适配器 + 读模型投影（`listener`）；`app` = Spring 装配。

## Goals / Non-Goals

**Goals:**
- 设备状态变化从"客户端轮询"改为"服务端推送"，页面零轮询。
- 推送两类消息：`snapshot`（与 `query/status` 同结构的全量状态）+ `event`（离散运动事件，驱动动画）。
- 支持多客户端订阅、按 deviceId 隔离、断线重连、心跳与失效会话清理。
- 复用现有读模型与事件源，不引入 STOMP/SockJS 与前端新依赖。

**Non-Goals:**
- 多后端实例的跨实例广播（需要 Redis/消息中间件，本次不做）。
- 用 WebSocket 取代 HTTP 控制命令（命令仍走 POST，保证与现有约定/幂等一致）。
- 鉴权体系（与现有 REST 一致，暂不引入 token 校验）。
- 任务/告警等全量实时化的重构（仅覆盖设备运动相关事件，其余保持查询接口）。

## Decisions

### D1. 原生 WebSocket + JSON 文本帧，而非 STOMP/SockJS
- 决策：`spring-boot-starter-websocket` 提供 `WebSocketHandler`，报文为 UTF-8 JSON；前端用浏览器原生 `WebSocket`。
- 理由：场景是"服务端单向推送 + 少量订阅控制"，STOMP 的订阅语义、SockJS 的兼容回退都是额外成本；原生方案前端零依赖、后端无 `spring-messaging` 抽象层，便于直接复用 `DeviceStatusVO`。
- 备选：STOMP over WebSocket（Spring 原生 `@MessageMapping` + SimpleBroker）——广播/订阅语义现成，但前端需 `@stomp/stompjs`，且需引入 message broker 概念；当前需求不需要。

### D2. 快照 + 事件双通道
- 决策：连接/订阅即推 `snapshot`；运动发生时推 `event`；两者都可能触发一次合并后的 `snapshot`。
- 理由：状态一致性只依赖一个全量结构（`DeviceStatusVO`，与查询接口同一代码路径），避免客户端自行推导状态机导致漂移；动画需要"发生了什么"的离散信号，必须保留 `event`。
- 备选：只推增量 → 客户端状态易漂移、断线后难自愈；只推快照 → 无法精确触发动画且推送量更大。

### D3. 事件 → deviceId 解析与订阅隔离
- 决策：
  - 事件自带 `deviceId`（`DeviceStatusChangedEvent`、`DeviceLock*Event`、`Drive*Event`、`Drum*Event`）→ 定向推送；
  - 无 `deviceId` 的事件按资源反查：`discId → disc.device_id`、`driveId → drive.device_id`（MyBatis-Plus Service 单键查询）；
  - `robotId`/`magazineId` 无法反查（`robot_arm`/`magazine` 表与事件均无 `device_id`）→ 回退为"推送给全部已订阅会话"。
- 理由：现阶段是单设备部署（`deviceId` 默认 1），回退路径无实际泄漏风险，同时避免为补 `deviceId` 而改动领域事件与表结构。
- 备选：给 RobotArm/Magazine 聚合与表补 `deviceId`（严格隔离，但涉及领域模型 + Flyway 迁移，超出本次范围）→ 记为 Open Question。

### D4. 150ms 快照合并（coalescing）
- 决策：收到运动事件时，逐条立即推 `event`，同时把该 deviceId 标记为 dirty；由单线程调度器在 150ms 窗口后统一生成并推送一次 `snapshot`。
- 理由：一次转移会产生连续事件（旋转→取盘→移动→放盘），逐个生成快照既慢又无意义；合并不改变最终状态。
- 备选：无合并（推送风暴、DB 读放大）；更长窗口（状态滞后明显）。

### D5. 适配器位置与线程安全
- 决策：`device-job-infrastructure/.../ws/` 放三件套 —— `DeviceWebSocketHandler`（连接/订阅报文处理）、`DeviceSubscriptionRegistry`（会话→订阅集合）、`DeviceEventStreamPublisher`（`EventBus` 订阅 + 映射 + 合并推送）；`device-job-app/config/WebSocketConfig` 仅做注册与放行。
- 决策：每个会话用 `ConcurrentWebSocketSessionDecorator` 包装（发送缓冲上限 + 发送超时），发送失败即注销会话。
- 理由：WS 推送本质上与 `listener/*ViewListener` 同构（都是"订阅领域事件 → 对外投影"），放 infrastructure 与现有架构一致；`EventBus` 是同步分发，必须保证 handler 内不阻塞（合并 + 装饰器解决）。
- 备选：放 `trigger` 层 —— 但事件桥接不是 HTTP 接口适配，且会与读模型投影分居两层。

### D6. 报文协议
```jsonc
// 客户端 → 服务端
{"action":"subscribe","deviceId":1}
{"action":"unsubscribe","deviceId":1}

// 服务端 → 客户端
{"type":"snapshot","deviceId":1,"ts":1758800000000,"payload":{ /* DeviceStatusVO */ }}
{"type":"event","event":"DRUM_ROTATED","deviceId":1,"ts":1758800000000,"payload":{"fromColumn":0,"toColumn":2}}
{"type":"error","message":"设备不存在: 9"}
```
事件名映射（领域事件 → `event`）：

| 领域事件 | event | payload 关键字段 |
|---|---|---|
| `DrumRotatedEvent` | `DRUM_ROTATED` | `fromColumn`,`toColumn`,`taskId` |
| `DrumHomedEvent`（若有） | `DRUM_HOMED` | `taskId` |
| `RobotStateChangedEvent` | `ROBOT_STATE_CHANGED` | `oldStatus`,`newStatus`,`zPosition` |
| `DiscPickedEvent` | `DISC_PICKED` | `discId`,`robotId`,`sourceLocation` |
| `DiscPlacedEvent` | `DISC_PLACED` | `discId`,`robotId`,`targetType`,`targetRef` |
| `DiscMovedEvent` | `DISC_MOVED` | `discId`,`robotId` |
| `DiscReturnedEvent` | `DISC_RETURNED` | `discId`,`homeLocation` |
| `TrayEjectedEvent` / `TrayRetractedEvent` | `TRAY_EJECTED` / `TRAY_RETRACTED` | `driveId` |
| `DriveStatusChangedEvent` | `DRIVE_STATUS_CHANGED` | `driveId`,`oldStatus`,`newStatus` |
| `MagazineOpenedEvent` / `MagazineClosedEvent` | `MAGAZINE_OPENED` / `MAGAZINE_CLOSED` | `magazineId` |
| `DeviceStatusChangedEvent` | `DEVICE_STATUS_CHANGED` | `oldStatus`,`newStatus` |
| `DeviceLockAcquiredEvent` / `DeviceLockReleasedEvent` | `DEVICE_LOCK_ACQUIRED` / `DEVICE_LOCK_RELEASED` | `taskId` |

### D7. 前端客户端与页面接线
- 决策：新增 `src/api/ws/deviceStream.ts`（类 `DeviceStreamClient`：`connect/subscribe/unsubscribe/close`、事件回调、指数退避重连 1s→30s、`visibilitychange` 处理）；`index.vue` 删除 `setInterval`，改由客户端回调驱动；`useDrumAnimation` 抽出 `applySnapshot(status)`（复用现 `refresh` 的映射逻辑）与 `applyEvent(event, payload)`（动画触发），`refresh()` 保留为兜底/手动刷新。
- 决策：开发环境走 Vite 代理（`ws: true`，路径 `/devicejob/ws/devices` → 后端 `/ws/devices`），与现有 HTTP 代理同一 target。
- 理由：集中连接管理便于重连/卸载清理；抽 `applySnapshot` 避免查询与推送两套状态映射。
- 备选：在组件内直接 `new WebSocket` —— 重连与清理逻辑会散落在组件，易泄漏。

## Risks / Trade-offs

- [单实例内存订阅] 多后端实例时订阅不互通 → 明确 Non-Goal；扩实例时把 `DeviceEventStreamPublisher` 换成通过 Redis Pub/Sub / MQ 广播，接口不变。
- [robot/magazine 事件无 deviceId] 目前回退为全订阅广播 → 单设备无影响；补 `deviceId` 见 Open Questions。
- [EventBus 同步分发] handler 内做 I/O 会阻塞发布线程 → 只做入队/标记 + 异步合并推送，`ConcurrentWebSocketSessionDecorator` 串行化发送，发送失败即清理。
- [快照 150ms 延迟] 高频运动下状态显示最长滞后 150ms → 动画由 `event` 立即触发，仅"最终状态"延后，可接受。
- [断线期间的状态缺失] 重连后由 `snapshot` 全量补齐 → 客户端必须每次重连都重新 `subscribe` 并等待 `snapshot` 才认为在线。
- [快照载荷较大] `magazines` 当前返回 450 条，`snapshot` 每次携带全量 → 若成为瓶颈，后续给快照增 `lean=true`（去掉 magazines，改用按列查询）；记入 Open Questions。
- [无鉴权] `/ws/devices` 对外开放与现有 REST 相同 → 上线前与 REST 一起纳入鉴权。

## Migration Plan

1. 后端增量上线：新增 `spring-boot-starter-websocket` 依赖、`ws/` 适配器与 `WebSocketConfig`（不改动既有接口与表结构）。
2. 前端先接入 WS，但保留手动刷新与 `query/*` 兜底；验证通过后删除 `setInterval`（对应 tasks 顺序：先加通道，再删轮询）。
3. 回滚：删除前端 WS 接线并恢复 `setInterval` 即可退回轮询；后端 handler 可保留（无连接即无开销）。无数据库变更，无需数据迁移。

## Open Questions

1. 是否给 `RobotArm`/`Magazine` 聚合与表补 `device_id`（严格订阅隔离），还是维持"全订阅广播"回退？
2. `snapshot` 是否需要精简版（不带 `magazines`）以避免每 150ms 传输 450 条盘匣？
3. 是否为 `/ws/devices` 增加 token 鉴权（与 REST 鉴权同步规划）？
4. 事件名是否统一改为小写出线格式（`drum.rotated`）以便前端匹配？当前设计用大写下划线，与现有常量风格一致。
