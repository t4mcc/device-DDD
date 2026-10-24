## Context

当前 `Task` 只覆盖 `BURN` / `SCAN` / `MIGRATE` / `MOVE` 四类业务请求。页面上的盘匣、光驱、机械手维护按钮直接调用 `/api/devices/*` 手动用例，执行成功即返回，不创建 `Task`，因此任务台账看不到这些单步操作。

单步动作已有完整的应用层用例和领域端口：`OpenMagazineUseCase`、`CloseMagazineUseCase`、`EjectTrayUseCase`、`RetractTrayUseCase`、`PickDiscManualUseCase`、`PlaceDiscManualUseCase`。本次不重复实现硬件调用，而是增加一层“业务请求单”包装，让页面按钮和完整任务共用任务台账、事件与终态语义。

## Goals / Non-Goals

**Goals:**

- 六个单步动作可以通过页面按钮创建独立 `Task` 并下发。
- 任务记录“做了什么、针对哪个设备/盘匣/光盘/光驱、结果如何”。
- 复用现有手动用例，避免硬件调用和聚合更新逻辑出现第二套实现。
- 单步任务与完整任务共用 `TaskStatusView` 台账和 WebSocket 事件。
- 单步动作执行前获取设备执行权，避免与刻录/移盘任务并发操作硬件。

**Non-Goals:**

- 不把单步动作拆成新的 Process Manager，也不写入 `process_instance`。
- 不改变现有 `/api/devices/*` 手动接口的同步语义；它们继续作为底层维护入口。
- 不实现单步动作的取消、重试、断点恢复或跨步骤补偿。
- 不改变完整任务（BURN/SCAN/MIGRATE/MOVE）的编排逻辑。

## Decisions

### 决策 1：单步动作直接复用 `TaskType`

- `TaskType` 增加 `OPEN_MAGAZINE`、`CLOSE_MAGAZINE`、`PICK_DISC`、`PLACE_DISC`、`EJECT_TRAY`、`RETRACT_TRAY`，不额外区分动作枚举。
- `Task` 只保留 `taskType` 一个类型字段，不新增 `deviceAction`；动作类型就是任务类型。
- `Task` 增加 `magazineId`；其余目标信息复用现有 `deviceId`、`discId`、`driveId`、`targetLocation`。
- 取盘源位置不单独持久化：处理器根据 `discId` 从 `Disc.currentLocation` 解析盘匣/槽位。
- 放盘目标由 `driveId`（光驱）或 `targetLocation`（槽位/原位）表达；现有 `PlaceDiscManualUseCase` 的 SLOT 仅支持原位归还，`targetLocation` 目前用于任务记录与校验，任意槽位放盘不在本次范围。
- **理由**：Task 的业务类型本身就能表达单步动作，避免同一聚合里出现两个职责重叠的类型字段；任务台账直接展示 `task_type` 即可。
- **备选**：`DEVICE_ACTION` + 独立动作枚举。放弃，原因是 Task 出现两个类型字段，且读模型需要额外列。

### 决策 2：复用现有手动用例

- `DeviceActionTaskHandler` 根据 `taskType` 调用现有 `*UseCase`，不直接调用 `DeviceExecution`。
- 手动用例继续负责“端口成功 → 聚合更新 → 发布事件”的既有顺序；处理器只负责设备锁、任务终态和任务事件。
- `/api/devices/*` 保持不变，页面按钮不再默认使用它。
- **理由**：单步动作的硬件语义已经在手动用例中固化，重复实现会分叉。
- **备选**：在处理器中直接调用 `DeviceExecution`。放弃，原因是会绕过手动用例的聚合更新与错误处理。

### 决策 3：同步执行并返回最终状态

- `CreateDeviceActionTaskUseCase` 创建并保存 `Task`，发布 `DeviceActionTaskCreatedEvent`。
- `TaskDispatcher` 同步路由到 `DeviceActionTaskHandler`；处理器执行完成后更新任务，控制器重新读取任务并返回实际 `TaskResult`。
- **理由**：现有页面按钮是同步操作，单步动作耗时短；不引入新的队列/PM，保持实现简单。
- **备选**：异步执行、立即返回 `RUNNING`。放弃，原因是需要额外的任务执行器和前端等待逻辑，超出本次范围。

### 决策 4：设备锁由任务处理器统一管理

- 处理器在执行前通过 `DeviceRepository.load(deviceId)` 获取设备并 `acquireLock(taskId)`。
- 锁被占用时直接 `task.fail("DEVICE_LOCK_REJECTED", ...)`，不执行动作。
- 成功或失败后都释放锁；失败不调用 `TaskTerminationPolicy`，避免把单步硬件失败误判为盘/驱异常。
- **理由**：单步动作也可能与完整任务并发；统一锁语义比依赖页面禁用按钮可靠。

### 决策 5：任务读模型直接使用 `task_type`

- `task` 表只增加 `magazine_id`；`task_status_view` 不需要新增动作列。
- `TaskStatusViewListener` 在 `DeviceActionTaskCreatedEvent` 时把 `task_type` 写成具体动作（如 `PICK_DISC`），完成/失败继续复用现有 `TaskCompletedEvent` / `TaskFailedEvent` 投影。
- **理由**：动作就是任务类型，读模型无需再维护第二套动作字段。
- **迁移**：新增 Flyway `V39__device_action_task.sql`，只增加可空 `magazine_id`，无历史数据回填。

## Risks / Trade-offs

- **[单步动作与完整任务并发]** → 统一获取设备锁；锁冲突时任务失败并记录原因。
- **[同步 HTTP 阻塞]** → 单步动作耗时短；若未来动作变长，再引入异步执行器。
- **[失败后物理状态不确定]** → 手动用例只在硬件成功时更新聚合；失败任务记录错误，现场由操作员检查，不自动标记盘/驱异常。
- **[读模型字段]** → 只增加 `magazine_id`，动作类型直接复用 `task_type`，旧任务不受影响。
- **[页面按钮仍可能绕过任务接口]** → `/api/devices/*` 保留为维护入口；页面按钮统一改用任务 API，并在代码审查中约束。

## Migration Plan

1. 扩展 `TaskType`、`DeviceActionTaskRequest`、`DeviceActionTaskCreatedEvent`。
2. 扩展 `Task` / `TaskPO` / `TaskConverter` 与 Flyway `V39`。
3. 新增创建用例、处理器，扩展 `TaskDispatcher` 和 `TaskController`。
4. 扩展 `TaskStatusViewListener` 与前端任务 API/按钮。
5. 回滚：移除新增端点与前端调用，保留数据库可空列不影响旧代码；必要时新增回滚迁移删除列。

## Open Questions

- 页面是否需要在任务列表中直接展示 `taskType` 的中文名称？本次先由前端映射枚举，不新增独立字典表。
- 单步动作失败是否应产生告警？本次只记录任务失败，不新增告警规则；如需要可在后续变更接入 `AlarmService`。
