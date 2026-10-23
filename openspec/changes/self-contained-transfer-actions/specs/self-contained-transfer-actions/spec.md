## ADDED Requirements

### Requirement: transfer 流程动作完全自包含

系统 SHALL 让 BURN、SCAN、MIGRATE 的 actions 类各自实现完整的装载、执行、归还步骤，不得依赖共享的业务动作 helper。

#### Scenario: BURN 自包含

- **WHEN** 检查 `BurnProcessActions`
- **THEN** 它包含锁、绑定、预留、转筒、盘匣、取放盘、抽片、归还的全部实现，不引用 `TransferLoadReturnSupport`

#### Scenario: SCAN 自包含

- **WHEN** 检查 `ScanProcessActions`
- **THEN** 它包含完整的装载/归还实现，不引用其他流程的 actions

#### Scenario: MIGRATE 自包含

- **WHEN** 检查 `MigrateProcessActions`
- **THEN** 它包含完整的装载/归还实现，不引用其他流程的 actions

#### Scenario: 删除共享 helper

- **WHEN** 查看源码
- **THEN** 不存在 `TransferLoadReturnSupport` 类

### Requirement: 流程定义只依赖自己的 actions

系统 SHALL 让每个 transfer 流程定义只注入对应流程的 actions；修改一个流程的动作不得要求修改另外两个流程。

#### Scenario: BURN 定义

- **WHEN** 构造 `BurnProcessDefinition`
- **THEN** 它只依赖 `BurnProcessActions`

#### Scenario: SCAN 定义

- **WHEN** 构造 `ScanProcessDefinition`
- **THEN** 它只依赖 `ScanProcessActions`

#### Scenario: MIGRATE 定义

- **WHEN** 构造 `MigrateProcessDefinition`
- **THEN** 它只依赖 `MigrateProcessActions`

#### Scenario: 独立修改

- **WHEN** 只修改 BURN 的装载步骤
- **THEN** SCAN/MIGRATE 的动作实现不需要同步修改

### Requirement: 动作顺序与事件保持不变

系统 SHALL 保持现有设备动作顺序、领域事件和任务结果不变；内联动作不得改变流程行为。

#### Scenario: 装载

- **WHEN** 任一 transfer 流程进入装载阶段
- **THEN** 仍按锁 → 绑定 → 预留 → 转筒 → 开匣 → 取盘 → 关匣 → 移动 → 弹片 → 放盘 → 收片的顺序执行

#### Scenario: 执行

- **WHEN** 流程进入执行阶段
- **THEN** BURN/SCAN/MIGRATE 分别调用 `startBurn`/`startScan`/`startMigrate`，事件类型不变

#### Scenario: 归还

- **WHEN** 流程进入归还阶段
- **THEN** 仍按弹片 → 取盘 → 收片 → 转筒 → 开匣 → 移动 → 放盘 → 关匣的顺序执行

### Requirement: 生命周期基础设施可以共享

系统 SHALL 允许共享 `ProcessManager` 生命周期基类和 `AbstractTaskProcessManager` 的通用事件分发；共享范围不得包含任何业务流程动作。

#### Scenario: 生命周期复用

- **WHEN** 任一 PM 处理取消、超时、重试或恢复
- **THEN** 使用共享的生命周期基础设施

#### Scenario: 动作不共享

- **WHEN** 任一 PM 执行装载、执行或归还
- **THEN** 调用该流程自己的 actions 类，不调用其他流程的 actions

### Requirement: 测试验证独立动作

系统 SHALL 在测试中直接构造各自 actions，不得通过 mock 共享 helper 来验证三个流程。

#### Scenario: 测试构造

- **WHEN** 编写或修改 transfer 动作测试
- **THEN** 直接注入仓储、`DeviceExecution`、`StateSyncPolicy`、`EventBus` 到对应 actions

#### Scenario: 回归验证

- **WHEN** 运行完整测试
- **THEN** BURN/SCAN/MIGRATE 的动作测试均通过，且不存在共享 helper 的测试依赖
