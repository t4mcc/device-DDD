## ADDED Requirements

### Requirement: 流程实例以显式状态机推进

系统 SHALL 使用显式的流程状态与转移表驱动编排，而不是依赖计划游标或事件类型分支。

#### Scenario: 启动进入初始状态并执行首个动作

- **WHEN** `TaskDispatcher` 启动一个 MOVE 流程实例
- **THEN** 实例状态为 `CREATED`，PM 执行首个动作并在动作前持久化 `inFlightAction`

#### Scenario: 完成事件推进到下一状态

- **WHEN** 收到与当前 `inFlightAction` 匹配的完成事件
- **THEN** PM 清除 `inFlightAction`，按转移表进入下一状态并执行下一动作

#### Scenario: 不匹配的事件被忽略

- **WHEN** 收到的事件与当前 `inFlightAction` 不匹配
- **THEN** PM 记录告警并保持当前状态，不推进、不重复执行动作

### Requirement: 动作执行协议

系统 SHALL 在执行任何有副作用的动作前记录 `inFlightAction`，以保证崩溃后可判断动作结果是否未知。

#### Scenario: 动作前写穿

- **WHEN** PM 准备执行 `PICK_DISC`
- **THEN** 实例的 `inFlightAction=PICK_DISC` 先持久化，再调用领域行为/硬件

#### Scenario: 动作成功

- **WHEN** 对应完成事件到达
- **THEN** `inFlightAction` 清空，状态推进，并把可补偿动作写入补偿日志

#### Scenario: 动作抛异常

- **WHEN** 动作执行同步抛异常
- **THEN** PM 进入补偿流程，不再执行后续动作

### Requirement: 流程实例持久化与恢复

系统 SHALL 持久化流程实例的 `currentState`、`inFlightAction`、`context`、`status`、`compensationLog` 与 `lastError`，以支持崩溃恢复。

#### Scenario: 每次转移后持久化

- **WHEN** 状态发生转移
- **THEN** 实例被写穿到 `process_instance` 表

#### Scenario: 停在状态边界恢复

- **WHEN** 应用重启且实例 `inFlightAction` 为空
- **THEN** PM 从 `currentState` 继续执行，不重放已完成动作

#### Scenario: 动作中崩溃转人工

- **WHEN** 应用重启且实例 `inFlightAction` 非空
- **THEN** 实例标记 `MANUAL_REQUIRED`，不自动重试

#### Scenario: 遗留 MOVE 状态

- **WHEN** 启动时发现 `saga_state` 中仍有 RUNNING 的 MOVE 行
- **THEN** 标记为 `MANUAL_REQUIRED` 并记录原因，交由人工处理

### Requirement: MOVE 流程定义

系统 SHALL 为装盘（LOAD）提供显式状态与动作定义，保持现有动作顺序与业务语义。

#### Scenario: 装盘完整状态序列

- **WHEN** 源列未对准且目标光驱空闲
- **THEN** 状态按 `CREATED → LOCKED → BOUND → ROTATED → SOURCE_OPENED → PICKED → SOURCE_CLOSED → CARRIED → TRAY_EJECTED → PLACED → TRAY_RETRACTED → COMPLETED` 推进

#### Scenario: 源列已对准

- **WHEN** 转筒已对准源列
- **THEN** 流程跳过旋转动作，从 `BOUND` 直接进入 `SOURCE_OPENED`

### Requirement: 完成与失败终态

系统 SHALL 在流程结束时完成或失败任务，并释放设备执行权与流程实例。

#### Scenario: 流程成功

- **WHEN** 最后一步完成且任务存在
- **THEN** 任务标记 SUCCESS，释放设备执行权，删除流程实例

#### Scenario: 流程失败

- **WHEN** 任一动作失败或前置校验失败
- **THEN** 任务标记 FAILED，执行补偿与跨切面扫尾，保留失败原因

### Requirement: Process Manager 是唯一编排者

系统 SHALL 只由 Process Manager 推进流程状态；补偿能力通过 PM 持有的 `CompensationPolicy` 触发，不得引入平级 Saga 编排类。

#### Scenario: 失败时调用补偿协作者

- **WHEN** 某个动作失败
- **THEN** PM 调用 `CompensationPolicy` 执行补偿，而不是把流程委托给另一个 Saga 类

#### Scenario: 单一流程状态

- **WHEN** 流程运行中
- **THEN** 只有 `ProcessInstance.currentState` 作为流程进度的唯一来源，不存在第二套 Saga 状态

### Requirement: 与旧 Saga 共存

系统 SHALL 允许 Process Manager 与现有 `AbstractTransferSaga` 并存，按任务类型路由。

#### Scenario: MOVE 走 PM

- **WHEN** 收到 `MoveTaskCreatedEvent`
- **THEN** `TaskDispatcher` 启动 `MoveProcessManager`，不启动 `MoveSaga`

#### Scenario: 其他任务保持旧编排

- **WHEN** 收到 BURN/SCAN/MIGRATE 任务创建事件
- **THEN** 仍由对应 `AbstractTransferSaga` 子类处理，不写入 `process_instance`
