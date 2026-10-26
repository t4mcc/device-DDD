## ADDED Requirements

### Requirement: 所有任务统一由 TaskScheduler 调度

系统 SHALL 使用单一 `TaskScheduler` 调度所有 `TaskType`，不得按“单步任务 / 流程任务”或“直接任务 / PM 任务”分类调度。

#### Scenario: 新任务进入调度
- **WHEN** 任务创建为 `PENDING`
- **THEN** `TaskScheduler` 将该任务作为普通任务领取并调度

#### Scenario: 任务完成
- **WHEN** 一个任务进入终态
- **THEN** 调度器继续调度同一宿主设备的下一个 `PENDING` 任务

#### Scenario: 不存在任务类别分支
- **WHEN** 查看调度入口
- **THEN** 不存在 `DEVICE_ACTION` / MOVE / PM 的专用调度分支

### Requirement: 每个宿主设备同时只执行一个任务

系统 SHALL 以 `hostDeviceId` 为单位串行调度；同一宿主设备最多一个 `RUNNING` 任务。

#### Scenario: 设备空闲
- **WHEN** 宿主设备没有运行中任务
- **THEN** 调度器领取下一个 `PENDING` 任务并获取整机锁

#### Scenario: 设备忙碌
- **WHEN** 宿主设备已有运行中任务
- **THEN** 新任务保持 `PENDING`，等待下一次调度

### Requirement: TaskExecutor 按 TaskType 选择执行策略

系统 SHALL 通过 `TaskExecutor` 契约和 `TaskExecutorRegistry` 按 `TaskType` 选择执行器；执行器不得再区分任务类别。

#### Scenario: 刻录任务
- **WHEN** `TaskType` 为 `BURN`
- **THEN** 选择 `BurnTaskExecutor`

#### Scenario: 设备动作任务
- **WHEN** `TaskType` 为 `OPEN_MAGAZINE`
- **THEN** 选择 `OpenMagazineTaskExecutor`

#### Scenario: 未注册执行器
- **WHEN** 找不到对应 `TaskExecutor`
- **THEN** 任务失败并记录明确错误，不进入无限等待

### Requirement: 统一任务生命周期

系统 SHALL 让所有任务遵循 `PENDING → RUNNING → SUCCESS / FAILED / CANCELLED`，不因执行器类型产生不同状态机。

#### Scenario: 开始执行
- **WHEN** 调度器领取任务
- **THEN** 任务从 `PENDING` 变为 `RUNNING`

#### Scenario: 执行成功
- **WHEN** 执行器完成
- **THEN** 任务进入 `SUCCESS`

#### Scenario: 执行失败
- **WHEN** 执行器返回失败或抛异常
- **THEN** 任务进入 `FAILED` 并记录错误

### Requirement: 多步骤执行是执行器内部细节

系统 SHALL 将多步骤状态保存在任务执行状态中，不把多步骤任务建模为第二类任务。

#### Scenario: 刻录执行
- **WHEN** `BurnTaskExecutor` 执行多步骤流程
- **THEN** 步骤状态记录在任务执行状态中，调度器仍只看到一个任务

#### Scenario: 单步执行
- **WHEN** 设备动作执行器完成
- **THEN** 任务直接收敛终态，不创建单独任务类别

### Requirement: 启动恢复按 Task 处理

系统 SHALL 在启动时恢复 `PENDING` / `RUNNING` 任务；存在未完成硬件动作时转人工，不自动重放。

#### Scenario: 待调度任务恢复
- **WHEN** 应用启动发现 `PENDING` 任务
- **THEN** 调度器重新排队

#### Scenario: 执行中任务恢复
- **WHEN** 启动发现 `RUNNING` 任务且存在 `inFlightAction`
- **THEN** 标记为人工处理，不重复执行硬件动作

### Requirement: 外部契约不变

系统 SHALL 保持任务创建接口、任务读模型、领域事件字段和前端协议不变。

#### Scenario: 创建任务
- **WHEN** 调用现有任务接口
- **THEN** 请求/响应结构不变

#### Scenario: 任务列表
- **WHEN** 查询任务
- **THEN** 仍返回统一的任务列表，不暴露单步/流程分类
