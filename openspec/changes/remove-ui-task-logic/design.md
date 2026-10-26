## Context

滚筒模拟器页面当前有两套逻辑：后端已有统一的 `TaskScheduler`（按设备串行）、`MagazineRepository.findByCoordinate`、`DiscRepository.findByPosition` 和 WebSocket 快照/事件；前端 `useDrumAnimation.ts` 又实现了一套 `canRotate/canPick/canBurn` 规则，并在 `index.vue` 用 `:disabled` 把这些规则固化到控件上，同时用 4 秒定时器本地模拟刻录。

`add-device-stream-animation-protocol` 正在完善 WebSocket 的 `seq`、重连与动画队列；本次变更不改变该协议，只移除前端的业务判断层，让 UI 变成“命令透传 + 后端状态渲染”。

## Goals / Non-Goals

**Goals:**

- UI 不包含任何任务/设备业务规则；所有按钮与输入控件永不禁用。
- 每次点击都发送命令；合法性、资源解析、排队与执行全部由后端负责。
- 页面展示状态只来自后端快照和事件，特别是不再用本地定时器模拟刻录。
- 保留现有 REST 端点、3D 动画队列和视图交互。

**Non-Goals:**

- 不重做 WebSocket 协议、`seq`、重连与动画队列（由 `add-device-stream-animation-protocol` 负责）。
- 不引入鉴权、多设备切换或新的调度模型。
- 不在本变更中实现任务队列上限/去重（作为风险项记录）。
- 不改变真实硬件安全策略；越权/非法动作由后端拒绝并返回错误。

## Decisions

### 1. 请求改为“意图 + 位置”，后端解析资源 ID

任务请求 DTO 增加可选的位置字段，UI 不再计算 `magazineId`/`discId`：

| 命令 | UI 发送 | 后端解析 |
|------|---------|----------|
| 开/关盘匣 | `deviceId, column, layer, slot` | `MagazineRepository.findByCoordinate` → `magazineId` |
| 取盘 | `deviceId, column, layer, slot, discIndex` | `DiscRepository.findByPosition` → `discId` |
| 一键移盘 / 刻录 / 扫描 / 回迁 | 源位置 + `targetDriveId` | 同上解析 `discId`，并校验光驱 |
| 向后交盘 | `deviceId, targetType=DRIVE, driveId` | 使用机械手当前携带盘片 |
| 归还盘匣 | `deviceId, targetType=SLOT` | 使用携带盘片，按其 `homeLocation` 归还 |

显式传入的 `discId`/`magazineId` 优先，位置字段作为替代输入，保证旧调用方不受影响。

### 2. UI 只保留视图选择与动画

- 删除 `canRotate/canMoveArm/canPick/canDeliver/canMoveDisc/canBurn/canReturn` 以及所有 `if (!canX()) return`、状态前置校验和 `loading` 早退。
- 删除 `index.vue` 所有 `:disabled`；`loading` 仅用于显示请求中指示，不再阻止后续点击。
- 保留 `selectedColumn/selectedLayer/selectedSlot/selectedDisc/selectedDrive` 作为“用户当前看哪里”的视图状态；选择本身不发命令。
- `burnState` 改为由 `BURN_STARTED/BURN_COMPLETED/BURN_FAILED` 和快照 `drive.status` 驱动，删除 4 秒本地定时器。
- 动画队列属于展示层，保留；快照/事件仍可打断或校准动画。

### 3. 后端校验与排队是唯一规则来源

`CreateTaskUseCaseImpl` 负责：设备存在且已激活、位置/盘片/光驱存在、资源状态合法；失败时返回带 `errorCode`/`errorReason` 的 `TaskResult` 或由控制器返回 `R.fail`。`TaskScheduler` 继续按设备串行：运行中时新命令保持 `PENDING`，当前任务结束后自动执行下一条。

### 4. 刻录状态改由后端事件驱动

在 `DeviceEventMapper` 增加 `BurnStartedEvent`、`BurnCompletedEvent`、`BurnFailedEvent` 到 `BURN_STARTED/BURN_COMPLETED/BURN_FAILED` 的映射；`HardwareFactPolicy` 已把刻录开始/结束同步为光驱 `BUSY/IDLE`。前端只根据这些事件和快照更新显示，不再自行计时。

### 5. 错误展示与可点击性

命令失败时 UI 展示后端返回的 `errorReason`/`message`，控件保持可点击；不做“失败后禁用”的本地状态。

## Risks / Trade-offs

- 连续点击会创建多个排队任务 → 后端串行保证不并发；任务队列上限/相同命令去重留作后续优化，本次明确接受该风险。
- 非法动作从“点不了”变成“点了才报错” → 操作员会看到后端错误码；这是本次需求的预期行为。
- 快照/事件到达时可能打断当前动画 → 动画队列已有校准机制，保持现状。
- 断线重连时只能从光驱 `BUSY` 判断“忙碌”，不一定能区分刻录/扫描 → 先按后端状态展示；如需精确区分，后续在 `DriveStatusVO` 暴露当前任务类型。
- 请求 DTO 扩展 → 全部新增字段可选，旧客户端继续可用；部署顺序为先后端后前端。

## Migration Plan

1. 后端先发布：扩展任务请求 DTO、位置解析、校验和刻录事件映射；此时旧 UI 仍可正常调用。
2. 前端随后发布：移除 `can*`、`:disabled`、本地刻录定时器。
3. 回滚前端即可恢复到旧交互；后端保持向后兼容，无需回滚。

## Open Questions

- 是否为同一设备的重复命令增加队列上限或合并策略（例如连续点击同一列只保留最后一条）。
- 是否在 `DriveStatusVO` 中暴露当前任务类型，以便断线重连后精确显示“刻录中/扫描中”。
