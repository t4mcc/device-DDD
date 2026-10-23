## ADDED Requirements

### Requirement: 四类任务各自拥有独立 Process Manager

系统 SHALL 为 MOVE、BURN、SCAN、MIGRATE 分别提供独立的 Process Manager、流程定义、状态枚举和动作枚举，不得让 BURN/SCAN/MIGRATE 共用同一个流程定义。

#### Scenario: BURN 独立流程

- **WHEN** 创建 BURN 任务
- **THEN** 由 `BurnProcessManager` 使用 `BurnProcessDefinition` 推进，不经过 SCAN/MIGRATE 的定义

#### Scenario: SCAN 独立流程

- **WHEN** 创建 SCAN 任务
- **THEN** 由 `ScanProcessManager` 使用 `ScanProcessDefinition` 推进

#### Scenario: MIGRATE 独立流程

- **WHEN** 创建 MIGRATE 任务
- **THEN** 由 `MigrateProcessManager` 使用 `MigrateProcessDefinition` 推进

#### Scenario: MOVE 独立流程

- **WHEN** 创建 MOVE 任务
- **THEN** 由 `MoveProcessManager` 使用现有 MOVE 定义推进

### Requirement: 任务派发按类型直接选择 PM

系统 SHALL 在 `TaskDispatcher` 中按 `TaskType` 直接选择对应 Process Manager，不得再通过共享 `ProcessDefinitionRegistry` 查定义。

#### Scenario: 创建 BURN

- **WHEN** 发布 `BurnTaskCreatedEvent`
- **THEN** `TaskDispatcher` 调用 `BurnProcessManager.start(context)`

#### Scenario: 创建 SCAN

- **WHEN** 发布 `ScanTaskCreatedEvent`
- **THEN** `TaskDispatcher` 调用 `ScanProcessManager.start(context)`

#### Scenario: 创建 MIGRATE

- **WHEN** 发布 `MigrateTaskCreatedEvent`
- **THEN** `TaskDispatcher` 调用 `MigrateProcessManager.start(context)`

#### Scenario: 创建 MOVE

- **WHEN** 发布 `MoveTaskCreatedEvent`
- **THEN** `TaskDispatcher` 调用 `MoveProcessManager.start(context)`

### Requirement: PM 只推进自己的流程实例

系统 SHALL 在公共事件处理前校验 `process_instance.definition_key`；PM MUST 忽略不属于自己的实例事件，不得因此推进、失败或记录误导性日志。

#### Scenario: 公共机械事件

- **WHEN** `DrumRotated`、`DiscPicked`、`DiscMoved`、`DiscPlaced`、`MagazineOpened` 等事件发布
- **THEN** 四个 PM 都收到事件，但只有 `definitionKey` 匹配的 PM 推进实例

#### Scenario: 跨类型事件

- **WHEN** `BurnProcessManager` 收到 `ScanCompletedEvent`
- **THEN** 它忽略该事件，不改变 BURN 实例

#### Scenario: 非本类型实例

- **WHEN** PM 收到属于其他任务的事件
- **THEN** 不调用 `onCompleted`、`fail` 或 `markManualRequired`

### Requirement: 执行阶段不再按 TaskType 分支

系统 SHALL 在三个 transfer 动作类中分别实现执行动作：BURN 调用 `startBurn`，SCAN 调用 `startScan`，MIGRATE 调用 `startMigrate`；共享 helper 只能包含机械装载/归还步骤，不得包含 `switch (taskType)`。

#### Scenario: BURN 执行

- **WHEN** BURN 流程进入执行阶段
- **THEN** `BurnProcessActions` 调用 `startBurn`

#### Scenario: SCAN 执行

- **WHEN** SCAN 流程进入执行阶段
- **THEN** `ScanProcessActions` 调用 `startScan`

#### Scenario: MIGRATE 执行

- **WHEN** MIGRATE 流程进入执行阶段
- **THEN** `MigrateProcessActions` 调用 `startMigrate`

#### Scenario: 共享 helper 边界

- **WHEN** 三个动作类执行装载/归还
- **THEN** 它们可以调用同一机械步骤 helper，但状态机、动作枚举和执行分支仍各自独立

### Requirement: 公共生命周期能力保持不变

系统 SHALL 保留取消、超时、重试、启动恢复、终态收敛、`process_instance` 持久化和只读查询能力；拆分 PM 不得改变这些语义。

#### Scenario: 取消

- **WHEN** 任一任务取消
- **THEN** 对应 PM 将流程置为 `CANCELLED` 并执行终态收敛

#### Scenario: 超时

- **WHEN** 任一流程超过 deadline
- **THEN** watchdog 将其置为 `MANUAL_REQUIRED`

#### Scenario: 重试

- **WHEN** 可重试动作失败且未达到 `maxRetries`
- **THEN** 对应 PM 在动作边界重试

#### Scenario: 查询

- **WHEN** 调用 `/api/process/query` 或 `/api/process/query/running`
- **THEN** 返回的 `definitionKey` 为 `MOVE` / `BURN` / `SCAN` / `MIGRATE`

### Requirement: 恢复按 definitionKey 选择 PM

系统 SHALL 在启动恢复时按 `process_instance.definition_key` 选择对应 PM；未知或历史 `TRANSFER` 实例 MUST 标记 `MANUAL_REQUIRED`，不得交给任意新 PM 推进。

#### Scenario: 恢复 BURN 实例

- **WHEN** 启动时存在 `definition_key=BURN` 的运行实例
- **THEN** `BurnProcessManager` 负责恢复

#### Scenario: 恢复 SCAN 实例

- **WHEN** 启动时存在 `definition_key=SCAN` 的运行实例
- **THEN** `ScanProcessManager` 负责恢复

#### Scenario: 恢复 MIGRATE 实例

- **WHEN** 启动时存在 `definition_key=MIGRATE` 的运行实例
- **THEN** `MigrateProcessManager` 负责恢复

#### Scenario: 历史 TRANSFER 实例

- **WHEN** 启动时存在 `definition_key=TRANSFER` 的运行实例
- **THEN** 将其标记 `MANUAL_REQUIRED`，不自动选择 PM

### Requirement: API、事件和前端协议不变

系统 SHALL 保持现有任务请求、领域事件、WebSocket 消息和查询响应结构不变；本次只改变内部 PM 组织方式。

#### Scenario: 创建任务接口

- **WHEN** 客户端调用 `/api/tasks/burn`、`/scan`、`/migrate`、`/move`
- **THEN** 请求与响应结构与拆分前一致

#### Scenario: 设备事件

- **WHEN** 流程推进发布 `BurnCompleted`、`ScanCompleted`、`MigrationCompleted` 等事件
- **THEN** 事件类型与字段保持不变
