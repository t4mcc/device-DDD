## Why

`Task.deviceId` 同时被理解成“整机设备”和“部件设备”，和 `DriveId` / `MagazineId` 等部件 ID 混在一起，字段语义不清。整机设备是任务所属的宿主设备，创建时由应用层根据光驱/盘匣反查确定，并在任务生命周期内不变。

将任务上的整机引用统一命名为 `hostDeviceId`，与部件 ID 明确区分。

## What Changes

- `Task.deviceId` 重命名为 `Task.hostDeviceId`，并补充字段注释：
  - 整机设备 ID
  - 创建时由应用层从 spec 中的部件（光驱/盘匣）反查写入
  - 用于调度分组和整机资源锁
  - 任务生命周期内不变
- `Task.assignExecutor(...)` 重命名为 `Task.assignHostDevice(...)`。
- `TaskFactory` 的参数、`TaskPO`、`TaskConverter`、`TaskDispatcher`、`MoveTaskHandler`、`DeviceActionTaskHandler` 同步改名。
- 单步动作创建命令和请求中的整机字段由 `deviceId` 改为 `hostDeviceId`；部件 ID 继续使用 `driveId` / `magazineId` / `discId`。
- `DeviceActionTaskCreatedEvent.deviceId` 重命名为 `hostDeviceId`。
- `task` 表 `device_id` 列重命名为 `host_device_id`；新增 Flyway 迁移。
- **BREAKING** 内部领域/应用 API 和单步动作请求字段改名；HTTP 路径不变。

## Capabilities

### New Capabilities

- `task-host-device`: 任务宿主设备 ID 的命名、创建来源、生命周期和与部件 ID 的边界。

### Modified Capabilities

<!-- openspec/specs/ 当前为空，无既有主规格需要修改。 -->

## Impact

- `device-job-domain`：`Task`、`TaskFactory`、`DeviceActionTaskCreatedEvent`、`CreateDeviceActionTaskCommand`。
- `device-job-case`：创建用例、调度器、MOVE/单步处理器。
- `device-job-infrastructure`：`TaskPO`、`TaskConverter`、任务仓储映射。
- `device-job-trigger`：单步动作请求字段。
- `device-job-ui`：单步动作请求参数。
- `device-job-app`：Flyway 迁移重命名 `task.device_id`。
- 测试：按当前约定暂不修改测试，后续再补改名相关测试。
