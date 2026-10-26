## Context

`TaskController` 目前用 `/api/tasks/device-action` + 通用 `DeviceActionTaskRequest` 接收所有设备动作，再用 `taskType` 和 `if` 分支校验。这样调用方看到一个“万能请求”，字段大部分可空，类型上无法知道某个任务需要哪些资源，也保留了“单步设备动作任务”这个特殊概念。

所有任务都应拥有独立请求类型和独立入口；底层仍统一进入 `CreateTaskUseCase.create(CreateTaskCommand)`。

## Goals / Non-Goals

**Goals:**

- 每个 `TaskType` 一个请求 DTO。
- 每个任务类型一个创建端点。
- 请求 DTO 只包含该任务需要的字段，非法组合不可表达。
- `TaskController` 不再按 `taskType` 做 if 校验。
- 前端按任务类型调用对应 API。
- 统一创建用例和工厂不变。

**Non-Goals:**

- 不改变 `TaskType`、`TaskSpec`、`TaskExecutor`、调度器。
- 不改变任务状态机、读模型和 WebSocket。
- 不保留通用 `/device-action` 端点。
- 不修改测试；测试按当前约定延后。

## Decisions

### 决策 1：每种任务一个请求 DTO

新增：

- `BurnTaskRequest(taskId, discId, targetDriveId)`
- `ScanTaskRequest(taskId, discId, targetDriveId)`
- `MigrateTaskRequest(taskId, discId, targetDriveId)`
- `MoveTaskRequest(discId, targetDriveId)`
- `OpenMagazineTaskRequest(deviceId, magazineId)`
- `CloseMagazineTaskRequest(deviceId, magazineId)`
- `PickDiscTaskRequest(deviceId, discId)`
- `PlaceDiscTaskRequest(deviceId, discId, driveId, targetColumn, targetLayer, targetSlot, targetDiscIndex)`
- `EjectTrayTaskRequest(deviceId, driveId)`
- `RetractTrayTaskRequest(deviceId, driveId)`
- `RotateDrumTaskRequest(deviceId, column)`
- `HomeDrumTaskRequest(deviceId)`
- `MoveRobotArmTaskRequest(deviceId, layer, slot)`
- `HomeRobotArmTaskRequest(deviceId)`
- `ClearRobotFaultTaskRequest(deviceId)`
- `ClearDriveFaultTaskRequest(deviceId, driveId)`

删除 `DeviceActionTaskRequest` 和通用 `CreateTaskRequest`（由具体请求替代）。

### 决策 2：每个任务类型一个端点

端点：

- `/api/tasks/burn`
- `/api/tasks/scan`
- `/api/tasks/migrate`
- `/api/tasks/move`
- `/api/tasks/magazine/open`
- `/api/tasks/magazine/close`
- `/api/tasks/disc/pick`
- `/api/tasks/disc/place`
- `/api/tasks/drive/eject`
- `/api/tasks/drive/retract`
- `/api/tasks/drum/rotate`
- `/api/tasks/drum/home`
- `/api/tasks/robot/move`
- `/api/tasks/robot/home`
- `/api/tasks/robot/clear-fault`
- `/api/tasks/drive/clear-fault`

每个端点只把对应 DTO 映射为 `CreateTaskCommand`，不再携带 `taskType` 分支。

### 决策 3：DTO 自身表达必填资源

- DTO 构造/访问器只暴露该任务的资源。
- 必填字段为空时，在控制器映射前拒绝或由命令/工厂校验。
- 不再有“字段很多、按 taskType 决定哪些必填”的通用对象。

### 决策 4：前端按任务类型拆分 API

- `taskControl.ts` 为每个任务类型提供方法：
  - `createBurnTaskApi`
  - `createOpenMagazineTaskApi`
  - `createRotateDrumTaskApi`
  - ...
- 每个方法使用对应请求类型，不再调用通用 `createDeviceActionTaskApi`。
- 动画仍由 WebSocket 驱动。

### 决策 5：统一创建入口不变

- 所有新端点最终调用 `CreateTaskUseCase.create(CreateTaskCommand)`。
- `TaskFactory` 仍按任务类型选择 spec。
- 不新增任务类型专用 use case。

## Risks / Trade-offs

- **[端点数量增加]** → 每个端点逻辑很薄，统一委托创建用例。
- **[BREAKING API]** → 删除 `/api/tasks/device-action` 和 `DeviceActionTaskRequest`；前端同步更新。
- **[DTO 重复]** → 每个 DTO 只表达自己的资源，重复是为类型安全服务。
- **[测试延后]** → 生产代码先编译通过，测试后续统一修正。

## Migration Plan

1. 新增 16 个请求 DTO。
2. 拆分 `TaskController` 端点并删除通用动作校验。
3. 更新前端任务 API 和按钮调用。
4. 删除 `DeviceActionTaskRequest`、`CreateTaskRequest`。
5. 回滚：恢复通用请求/端点；任务创建用例不变。

## Open Questions

- `PlaceDiscTaskRequest` 的槽位目标是否使用 `targetColumn/layer/slot/discIndex` 四个字段，还是复用 `DiscPosition` 结构？当前倾向四个平铺字段，与现有请求一致。
- 是否保留旧 `/device-action` 作为兼容入口？当前不保留。
