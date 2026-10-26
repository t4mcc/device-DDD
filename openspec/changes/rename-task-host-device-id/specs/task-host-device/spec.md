## ADDED Requirements

### Requirement: Task 使用 hostDeviceId 表示整机设备

系统 SHALL 将 `Task` 的整机设备字段命名为 `hostDeviceId`，不得继续使用 `deviceId`。

#### Scenario: 字段命名
- **WHEN** 查看 `Task`
- **THEN** 只有 `hostDeviceId`，没有 `deviceId`

#### Scenario: 字段语义
- **WHEN** 查看 `hostDeviceId` 注释
- **THEN** 注释说明它是整机设备 ID、创建时由应用层从部件的宿主设备反查写入、用于调度分组和整机资源锁、任务生命周期内不变

### Requirement: 创建任务时由应用层写入 hostDeviceId

系统 SHALL 在创建任务时由应用层确定整机设备并调用 `assignHostDevice(hostDeviceId)`，不得由 Task 自行查仓储。

#### Scenario: 单步动作任务
- **WHEN** 创建单步设备动作任务
- **THEN** 请求携带的 `hostDeviceId` 写入任务

#### Scenario: 其他任务
- **WHEN** 创建刻录、扫描、回迁或移盘任务
- **THEN** 应用层根据部件反查宿主设备后写入任务

### Requirement: 任务级引用统一改名

系统 SHALL 在 `TaskFactory`、`TaskPO`、`TaskConverter`、`TaskDispatcher`、`MoveTaskHandler`、`DeviceActionTaskHandler` 和 `DeviceActionTaskCreatedEvent` 中使用 `hostDeviceId` 或 `hostDeviceId` 参数命名。

#### Scenario: 处理器读取
- **WHEN** `MoveTaskHandler` 或 `DeviceActionTaskHandler` 获取整机设备
- **THEN** 调用 `task.getHostDeviceId()`

#### Scenario: 事件字段
- **WHEN** 发布单步动作创建事件
- **THEN** 使用 `hostDeviceId`，不使用 `deviceId`

### Requirement: 部件 ID 命名保持不变

系统 SHALL 保持 `DriveId`、`MagazineId`、`DiscId` 及对应请求字段不变。

#### Scenario: 部件接口
- **WHEN** 调用部件级接口
- **THEN** `driveId`、`magazineId`、`discId` 语义不变

#### Scenario: 避免误用
- **WHEN** 代码同时引用任务宿主和光驱
- **THEN** 任务使用 `hostDeviceId`，光驱使用 `driveId`

### Requirement: 数据库列重命名

系统 SHALL 通过 Flyway 将 `task.device_id` 重命名为 `host_device_id`，并保持 `TaskPO` 映射。

#### Scenario: 迁移
- **WHEN** 应用 Flyway 迁移
- **THEN** `task` 表存在 `host_device_id`，不存在旧 `device_id`

#### Scenario: 读写任务
- **WHEN** 保存或加载 Task
- **THEN** 使用 `host_device_id` 列，不丢失原设备 ID

### Requirement: 单步动作请求字段改名

系统 SHALL 将 `POST /api/tasks/device-action` 的整机字段命名为 `hostDeviceId`；路径和响应结构不变。

#### Scenario: 请求
- **WHEN** 客户端提交单步动作请求
- **THEN** 使用 `hostDeviceId` 指定整机设备

#### Scenario: 响应
- **WHEN** 请求成功
- **THEN** 仍返回 `TaskResult`，字段结构不变
