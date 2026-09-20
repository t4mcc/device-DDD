## ADDED Requirements

### Requirement: Saga Interface
系统 SHALL 提供Saga接口，支持流程编排和补偿。

#### Scenario: Saga start
- **WHEN** Task开始执行
- **THEN** 对应的Saga开始执行，初始化流程上下文

#### Scenario: Saga event handling
- **WHEN** Saga收到领域事件
- **THEN** Saga根据事件类型和当前状态决定下一步操作

#### Scenario: Saga compensation
- **WHEN** Saga执行失败
- **THEN** Saga执行补偿操作，回退到安全状态

### Requirement: Burn Saga
系统 SHALL 实现BurnSaga，支持刻录流程编排。

#### Scenario: Burn flow start
- **WHEN** 刻录任务开始
- **THEN** BurnSaga执行：移盘 → 刻录 → 还盘

#### Scenario: Burn flow completion
- **WHEN** 刻录流程成功完成
- **THEN** BurnSaga发布TaskCompleted事件

#### Scenario: Burn flow failure
- **WHEN** 刻录流程失败
- **THEN** BurnSaga执行补偿操作，发布TaskFailed事件

### Requirement: Scan Saga
系统 SHALL 实现ScanSaga，支持扫描流程编排。

#### Scenario: Scan flow start
- **WHEN** 扫描任务开始
- **THEN** ScanSaga执行：移盘 → 扫描 → 还盘

#### Scenario: Scan flow completion
- **WHEN** 扫描流程成功完成
- **THEN** ScanSaga发布TaskCompleted事件

#### Scenario: Scan flow failure
- **WHEN** 扫描流程失败
- **THEN** ScanSaga执行补偿操作，发布TaskFailed事件

### Requirement: Migrate Saga
系统 SHALL 实现MigrateSaga，支持回迁流程编排。

#### Scenario: Migrate flow start
- **WHEN** 回迁任务开始
- **THEN** MigrateSaga执行：移盘 → 回迁 → 还盘（根据策略）

#### Scenario: Migrate flow completion
- **WHEN** 回迁流程成功完成
- **THEN** MigrateSaga发布TaskCompleted事件

#### Scenario: Migrate flow failure
- **WHEN** 回迁流程失败
- **THEN** MigrateSaga执行补偿操作，发布TaskFailed事件

### Requirement: Task Dispatcher
系统 SHALL 提供TaskDispatcher，根据任务类型启动对应的Saga。

#### Scenario: Dispatch burn task
- **WHEN** 收到BurnTaskCreated事件
- **THEN** TaskDispatcher启动BurnSaga

#### Scenario: Dispatch scan task
- **WHEN** 收到ScanTaskCreated事件
- **THEN** TaskDispatcher启动ScanSaga

#### Scenario: Dispatch migrate task
- **WHEN** 收到MigrateTaskCreated事件
- **THEN** TaskDispatcher启动MigrateSaga