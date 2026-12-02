## ADDED Requirements

### Requirement: 按任务类型选择执行策略

系统 SHALL 通过 `TaskExecutionStrategyFactory` 按 `TaskType` 选择执行策略：刻录、扫描、移盘、回迁、清理分别由 `BurnTaskStrategy`、`ScanTaskStrategy`、`MoveTaskStrategy`、`FetchTaskStrategy`、`CleanTaskStrategy` 处理。

#### Scenario: 刻录任务
- **WHEN** 调度器取出 `BURN` 任务
- **THEN** 选择 `BurnTaskStrategy` 启动刻录流程

#### Scenario: 清理任务
- **WHEN** 调度器取出 `CLEAN` 任务
- **THEN** 选择 `CleanTaskStrategy`，不要求光盘/光驱资源

### Requirement: 按任务类型选择资源策略

系统 SHALL 通过 `TaskResourceSelector` 按任务类型选择资源策略：光盘/光驱任务、扫描任务和无资源任务分别使用对应 `TaskResourceStrategy`。

#### Scenario: 扫描资源选择
- **WHEN** 调度 `SCAN` 任务
- **THEN** 使用 `ScanTaskResourceStrategy` 选择光盘和光驱

#### Scenario: 无资源任务
- **WHEN** 调度不需要硬件资源的任务
- **THEN** 使用 `NoResourceTaskResourceStrategy`，不占用光盘/光驱

### Requirement: 任务调度只做编排

系统 SHALL 让 `TaskScheduler`/`TaskDispatchService` 只负责任务取出、资源分配、策略选择和流程启动，不直接实现具体业务流程。

#### Scenario: 调度刻录任务
- **WHEN** 设备空闲且存在待执行刻录任务
- **THEN** 调度器分配资源并交给 `BurnTaskStrategy`，自身不执行刻录阶段

#### Scenario: 策略缺失
- **WHEN** 任务类型没有对应执行策略
- **THEN** 系统将任务标记失败并记录未注册策略
