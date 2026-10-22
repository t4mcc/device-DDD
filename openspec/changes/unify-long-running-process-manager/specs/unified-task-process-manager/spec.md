## ADDED Requirements

### Requirement: 四类任务统一入口

系统 SHALL 通过唯一的 `TaskProcessManager` 启动 MOVE/BURN/SCAN/MIGRATE 流程，而不是由 `TaskDispatcher` 按类型持有多个 PM。

#### Scenario: 按任务类型路由

- **WHEN** `TaskDispatcher` 收到任一 `*TaskCreatedEvent`
- **THEN** 只调用 `TaskProcessManager.start(context)`，由 PM 按 `TaskType` 选择流程定义

#### Scenario: 四种类型都受支持

- **WHEN** 启动 MOVE/BURN/SCAN/MIGRATE 任一任务
- **THEN** PM 能找到对应定义并进入初始状态，不需要额外分支

#### Scenario: 未知任务类型

- **WHEN** 启动上下文中的 `TaskType` 没有注册定义
- **THEN** PM 拒绝启动并返回明确错误，不创建流程实例

### Requirement: 流程定义注册表

系统 SHALL 用 `ProcessDefinitionRegistry` 维护 `TaskType → ProcessDefinition` 映射，新增任务类型只需注册定义。

#### Scenario: 注册现有定义

- **WHEN** 应用启动
- **THEN** `MoveProcessDefinition` 与 `TransferProcessDefinition` 被注册，分别覆盖 MOVE 与 BURN/SCAN/MIGRATE

#### Scenario: 新增类型不改 dispatcher

- **WHEN** 新增一个任务类型及对应 `ProcessDefinition`
- **THEN** 只需注册定义，`TaskDispatcher` 与 `TaskProcessManager` 无需修改

### Requirement: 单一流程状态来源

系统 SHALL 以 `ProcessInstance.currentState` 作为流程进度的唯一来源；不得再保留平级 PM 的第二套状态。

#### Scenario: 只有 TaskProcessManager 推进

- **WHEN** 任一任务运行中
- **THEN** 状态推进只发生在 `TaskProcessManager` 内，`MoveProcessManager` / `TransferProcessManager` 仅作为定义/策略存在

#### Scenario: 现有行为保持

- **WHEN** 迁移到统一入口后执行装盘或刻录
- **THEN** 动作顺序、事件与台账语义与迁移前一致
