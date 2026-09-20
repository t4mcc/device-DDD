## ADDED Requirements

### Requirement: Unified Task Aggregate
系统 SHALL 提供统一的Task聚合根，支持BURN、SCAN、MIGRATE三种任务类型。

#### Scenario: Create burn task
- **WHEN** 操作员创建刻录任务
- **THEN** 系统创建Task聚合，taskType设置为BURN，状态为CREATED

#### Scenario: Create scan task
- **WHEN** 操作员创建扫描任务
- **THEN** 系统创建Task聚合，taskType设置为SCAN，状态为CREATED

#### Scenario: Create migrate task
- **WHEN** 操作员创建回迁任务
- **THEN** 系统创建Task聚合，taskType设置为MIGRATE，状态为CREATED

### Requirement: Task State Machine
Task聚合 SHALL 实现完整的状态机，支持CREATED、PENDING、EXECUTING、COMPLETED、FAILED、CANCELLED状态。

#### Scenario: Task state transition
- **WHEN** Task状态为CREATED且资源分配成功
- **THEN** Task状态转换为PENDING

#### Scenario: Task execution start
- **WHEN** Task状态为PENDING且开始执行
- **THEN** Task状态转换为EXECUTING

#### Scenario: Task completion
- **WHEN** Task状态为EXECUTING且执行成功
- **THEN** Task状态转换为COMPLETED

#### Scenario: Task failure
- **WHEN** Task状态为EXECUTING且执行失败
- **THEN** Task状态转换为FAILED

#### Scenario: Task cancellation
- **WHEN** Task状态为CREATED或PENDING且操作员取消
- **THEN** Task状态转换为CANCELLED

### Requirement: Task Step Tracking
Task聚合 SHALL 跟踪任务执行步骤，支持INIT、ALLOCATING、MOVING、EXECUTING、RETURNING、COMPLETED步骤。

#### Scenario: Step progression
- **WHEN** Task开始资源分配
- **THEN** currentStep设置为ALLOCATING

#### Scenario: Step after allocation
- **WHEN** 资源分配完成
- **THEN** currentStep设置为MOVING

#### Scenario: Step after move
- **WHEN** 移盘完成
- **THEN** currentStep设置为EXECUTING

#### Scenario: Step after execution
- **WHEN** 执行动作完成
- **THEN** currentStep设置为RETURNING

#### Scenario: Final step
- **WHEN** 还盘完成
- **THEN** currentStep设置为COMPLETED