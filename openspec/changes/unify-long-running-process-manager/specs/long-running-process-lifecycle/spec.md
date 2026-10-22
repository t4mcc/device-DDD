## ADDED Requirements

### Requirement: 动作边界取消

系统 SHALL 在收到 `TaskCancelledEvent` 后停止启动新动作；无在途动作时立即取消并补偿，有在途动作时等待该动作完成后取消，无法安全取消则转人工。

#### Scenario: 状态边界取消

- **WHEN** 取消到达且 `inFlightAction` 为空
- **THEN** PM 不再执行后续动作，按补偿日志逆序补偿，实例状态为 `CANCELLED`

#### Scenario: 动作中取消

- **WHEN** 取消到达且 `inFlightAction` 非空
- **THEN** PM 记录 `cancelRequested`，等待该动作完成事件后再取消；期间不启动下一步

#### Scenario: 动作结果未知

- **WHEN** 取消到达后在途动作长时间没有完成
- **THEN** 实例转 `MANUAL_REQUIRED`，等待人工确认，不盲目继续

#### Scenario: 取消终态不被覆盖

- **WHEN** 取消后的补偿执行完成
- **THEN** 任务状态保持 `CANCELLED`，补偿不得把任务改写为 `FAILED`

### Requirement: 超时与卡死检测

系统 SHALL 记录流程最近进展时间与截止时间，并由 watchdog 检测长时间无进展的实例。

#### Scenario: 每次进展刷新时间

- **WHEN** 状态转移或动作完成
- **THEN** `ProcessInstance.lastProgressAt` 更新为当前时间

#### Scenario: 超时转人工

- **WHEN** 实例超过 `deadline` 仍处于 `RUNNING`
- **THEN** watchdog 将实例标记 `MANUAL_REQUIRED`（原因 `PROCESS_TIMEOUT`），发出告警，不自动推进

#### Scenario: 在途动作超时

- **WHEN** `inFlightAction` 长时间未完成
- **THEN** watchdog 记录超时动作与最后状态，转人工处理

### Requirement: 有界重试

系统 SHALL 只对幂等动作进行有界重试，超过 `maxRetries` 后转人工，不得无限重放。

#### Scenario: 可重试动作失败

- **WHEN** 动作失败且定义允许重试、`retryCount < maxRetries`
- **THEN** 增加 `retryCount`，重新执行该动作

#### Scenario: 超过重试上限

- **WHEN** `retryCount` 达到 `maxRetries`
- **THEN** 实例转 `MANUAL_REQUIRED`，保留最后错误与失败动作

#### Scenario: 非幂等动作不重试

- **WHEN** 动作被标记为非幂等且失败
- **THEN** 不自动重试，进入补偿/人工流程

### Requirement: 重启恢复

系统 SHALL 在应用重启后恢复 RUNNING 实例；状态边界继续，在途动作结果未知时转人工。

#### Scenario: 状态边界恢复

- **WHEN** 重启时 `inFlightAction` 为空
- **THEN** PM 从 `currentState` 继续执行

#### Scenario: 动作中崩溃

- **WHEN** 重启时 `inFlightAction` 非空
- **THEN** 实例标记 `MANUAL_REQUIRED`

### Requirement: 流程实例只读查询

系统 SHALL 提供按任务或设备查询流程实例的只读能力，返回当前状态、在途动作、补偿日志与最后错误。

#### Scenario: 按任务查询

- **WHEN** 调用方按 `taskId` 查询
- **THEN** 返回该任务的流程状态、状态机位置、在途动作、补偿日志与更新时间

#### Scenario: 运行中与终态

- **WHEN** 查询运行中或已完成的实例
- **THEN** 运行中返回实时状态；已完成的实例按保留策略返回或明确不存在

### Requirement: 完成与失败语义保持

系统 SHALL 保持现有成功/失败语义：成功标记任务 SUCCESS 并释放执行权；失败执行补偿、标记 FAILED 并告警。

#### Scenario: 流程成功

- **WHEN** 最后一步完成
- **THEN** 任务 SUCCESS、释放执行权、删除流程实例

#### Scenario: 流程失败

- **WHEN** 动作失败或前置校验失败
- **THEN** 按补偿日志逆序补偿，任务 FAILED，实例 FAILED/MANUAL_REQUIRED
