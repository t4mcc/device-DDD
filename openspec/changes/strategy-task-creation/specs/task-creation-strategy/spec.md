## ADDED Requirements

### Requirement: 每种任务类型使用独立创建策略

系统 SHALL 为每个 `TaskType` 提供 `TaskCreationStrategy`，策略负责把 `CreateTaskCommand` 映射为对应 `TaskFactory` 创建方法。

#### Scenario: 刻录策略
- **WHEN** 创建 `TaskType.BURN` 任务
- **THEN** 选择 `BurnTaskCreationStrategy`

#### Scenario: 转筒策略
- **WHEN** 创建 `TaskType.ROTATE_DRUM` 任务
- **THEN** 选择 `RotateDrumTaskCreationStrategy`

#### Scenario: 策略不生成 ID
- **WHEN** 策略创建任务
- **THEN** `taskId` 由用例传入，策略不调用 ID 生成器

### Requirement: 注册表按 TaskType 选择策略

系统 SHALL 提供 `TaskCreationStrategyRegistry`，根据 `TaskType` 返回对应策略。

#### Scenario: 查找策略
- **WHEN** 用例请求某个 `TaskType`
- **THEN** 注册表返回唯一策略

#### Scenario: 未注册策略
- **WHEN** 某个 `TaskType` 没有策略
- **THEN** 创建任务失败并返回明确错误

### Requirement: 创建用例不再包含类型分支

系统 SHALL 让 `CreateTaskUseCaseImpl` 只执行公共流程，不包含按 `TaskType` 的 if/switch 创建分支。

#### Scenario: 用例创建
- **WHEN** 调用 `create(CreateTaskCommand)`
- **THEN** 用例生成 ID、获取策略、创建任务、解析宿主设备、保存并发布事件

#### Scenario: 新增任务类型
- **WHEN** 新增一个 `TaskType`
- **THEN** 只需新增策略，不修改 `CreateTaskUseCaseImpl`

### Requirement: 任务工厂保持底层构造职责

系统 SHALL 保留 `TaskFactory` 作为任务构造器，策略委托工厂创建对应 Task。

#### Scenario: 策略委托
- **WHEN** 策略处理刻录任务
- **THEN** 调用 `TaskFactory.createBurn`

#### Scenario: 工厂不变
- **WHEN** 查看 `TaskFactory`
- **THEN** 创建方法和事件字段保持不变

### Requirement: 外部契约不变

系统 SHALL 保持任务端点、请求 DTO、`CreateTaskCommand`、调度和执行器不变。

#### Scenario: HTTP
- **WHEN** 调用现有任务端点
- **THEN** 请求/响应结构不变

#### Scenario: 调度
- **WHEN** 任务创建完成
- **THEN** 仍由 `TaskScheduler` 统一调度
