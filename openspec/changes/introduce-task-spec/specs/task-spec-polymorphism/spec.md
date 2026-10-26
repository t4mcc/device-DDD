## ADDED Requirements

### Requirement: Task 使用单一 TaskSpec 表达任务类型与资源

系统 SHALL 让 `Task` 只保存 `TaskSpec spec` 作为任务类型与类型专属资源的载体，`Task` 不再保存平铺的 `taskType`、`magazineId`、`discId`、`driveId`、`targetLocation` 字段。

#### Scenario: 读取任务类型
- **WHEN** 查看 `Task`
- **THEN** `task.getTaskType()` 返回 `task.spec().type()`

#### Scenario: 资源字段不在 Task 上平铺
- **WHEN** 查看 `Task` 的字段
- **THEN** 只存在 `taskId`、`spec`、`deviceId`、`status`、`errorCode`、`errorReason` 等公共字段

#### Scenario: 非法资源组合不可构造
- **WHEN** 尝试构造“开匣任务 + 光驱 ID”或“刻录任务 + 盘匣 ID”
- **THEN** 编译期或 spec 构造期拒绝该组合

### Requirement: TaskSpec 按任务类型显式声明资源

系统 SHALL 提供密封 `TaskSpec` 及以下实现，每个实现的 `type()` 返回对应 `TaskType`：

- `BurnSpec` / `ScanSpec` / `MigrateSpec`：光盘、目标光驱（创建时均必填）
- `MoveSpec`：光盘、目标光驱
- `OpenMagazineSpec` / `CloseMagazineSpec`：盘匣
- `PickDiscSpec`：光盘
- `PlaceDiscSpec`：光盘、光驱或目标槽位
- `EjectTraySpec` / `RetractTraySpec`：光驱

#### Scenario: 刻录任务资源
- **WHEN** 创建 `BurnSpec`
- **THEN** spec 只表达光盘和目标光驱，不包含盘匣或目标槽位

#### Scenario: 开匣任务资源
- **WHEN** 创建 `OpenMagazineSpec`
- **THEN** spec 只表达盘匣

#### Scenario: 放盘任务资源
- **WHEN** 创建 `PlaceDiscSpec`
- **THEN** spec 表达光盘，以及光驱或目标槽位之一

### Requirement: TaskFactory 选择对应的 spec

系统 SHALL 通过 `TaskFactory` 创建任务，`TaskFactory` 负责选择 spec 并生成任务；`Task.createXxx` 如保留只能委托 `TaskFactory`。

#### Scenario: 创建刻录任务
- **WHEN** 调用 `TaskFactory.createBurn(taskId, source, driveId)`
- **THEN** 创建 `Task`，其 spec 为 `BurnSpec`

#### Scenario: 创建单步动作任务
- **WHEN** 调用 `TaskFactory.createDeviceAction(taskId, source, taskType, ...)`
- **THEN** 创建与 `taskType` 对应的 spec，并拒绝不匹配的资源组合

#### Scenario: 创建移盘任务
- **WHEN** 调用 `TaskFactory.createMove(taskId, source, discId, driveId)`
- **THEN** 创建 `MoveSpec`，光盘和光驱都必须非空

### Requirement: 资源分配通过 spec 替换

系统 SHALL 让需要资源分配的 spec 提供 `assign(discId, driveId)`，由 `Task.assignDiscAndDrive` / `foundDiscAndDrive` 替换 spec，而不是修改 Task 的平铺字段。

#### Scenario: 刻录任务分配光盘
- **WHEN** 资源分配策略为 `BurnSpec` 选择光盘
- **THEN** `Task` 的 spec 替换为带 `discId` 的新 `BurnSpec`

#### Scenario: 单步动作不参与资源分配
- **WHEN** 对 `OpenMagazineSpec` 任务调用资源分配
- **THEN** spec 保持不变，不生成光盘或光驱字段

### Requirement: 调度器和处理器按 spec 匹配

系统 SHALL 让 `TaskDispatcher`、`MoveTaskHandler`、`DeviceActionTaskHandler` 和终态策略读取 `task.spec()`，按具体 spec 或 `spec.type()` 路由，不依赖平铺资源 getter。

#### Scenario: 移盘任务处理
- **WHEN** `TaskDispatcher` 收到 `MoveSpec` 任务
- **THEN** 交给 `MoveTaskHandler`，并从 `MoveSpec` 读取光盘和光驱

#### Scenario: 单步动作处理
- **WHEN** `TaskDispatcher` 收到单步动作 spec
- **THEN** 交给 `DeviceActionTaskHandler`，处理器按具体 spec 构造对应手动命令

#### Scenario: 无光驱任务终态
- **WHEN** 取消一个没有光驱资源的 spec 任务
- **THEN** `TaskTerminationPolicy` 不释放光驱

### Requirement: 持久化保持现有表结构

系统 SHALL 在 `TaskConverter` 中完成 `TaskSpec` 与现有 `task` 表平铺列的双向映射，不新增数据库字段。

#### Scenario: 保存任务
- **WHEN** `Task` 的 spec 为 `PlaceDiscSpec`
- **THEN** `TaskPO` 写入对应的 `disc_id`、`drive_id`、`target_*` 列

#### Scenario: 加载任务
- **WHEN** 从 `TaskPO` 的 `task_type` 加载任务
- **THEN** 构造对应的 spec；非法列组合抛出异常

### Requirement: 外部契约保持不变

系统 SHALL 保持现有 HTTP 请求/响应、领域事件字段、任务读模型列和前端协议不变。

#### Scenario: 创建任务接口
- **WHEN** 调用现有 `/api/tasks/*`
- **THEN** 请求和响应结构与改造前一致

#### Scenario: 任务事件
- **WHEN** 任务创建、开始、完成或失败
- **THEN** 现有事件字段不变，事件值从 spec 读取
