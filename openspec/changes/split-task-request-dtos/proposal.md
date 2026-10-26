## Why

当前用一个通用的 `DeviceActionTaskRequest` 承载旋转、盘匣、光驱、机械手、清故障等所有设备动作，再在 `TaskController` 里用 `taskType` 和 `if` 分支校验。这仍然保留了“单步设备动作任务”这个特殊概念，而且请求字段大量可空，调用方无法从类型上知道某个任务需要哪些参数。

所有动作都是任务，每个任务应有自己的请求类型和入口。

## What Changes

- 为每个 `TaskType` 提供独立请求 DTO，不再使用通用 `DeviceActionTaskRequest`。
- 每个任务类型提供独立创建端点，例如：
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
- 删除 `POST /api/tasks/device-action` 和 `DeviceActionTaskRequest`。
- `TaskController` 不再有 `taskType` 分支校验；每个端点只映射自己的 DTO 到统一 `CreateTaskCommand`。
- `CreateTaskUseCase.create(CreateTaskCommand)` 保持不变，仍是唯一创建用例。
- 前端任务 API 拆成对应方法；设备控制按钮调用对应任务方法。
- **BREAKING** 删除通用设备动作端点和请求体。

## Capabilities

### New Capabilities

- `typed-task-requests`: 每种任务使用独立请求 DTO 和独立创建端点，统一进入 `CreateTaskUseCase`。

### Modified Capabilities

<!-- openspec/specs/ 当前为空，无既有主规格需要修改。 -->

## Impact

- `device-job-type`：新增 16 个任务请求 DTO，删除 `DeviceActionTaskRequest`。
- `device-job-trigger`：`TaskController` 按任务类型拆端点，删除通用动作校验。
- `device-job-ui`：任务 API 拆成按任务类型的方法。
- `device-job-case` / `domain`：`CreateTaskUseCase` 和 `TaskFactory` 不变。
- 测试：按当前约定暂不修改测试，后续再补请求 DTO 和端点测试。
