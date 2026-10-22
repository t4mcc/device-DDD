## ADDED Requirements

### Requirement: 失败直接进入终态

系统 SHALL 在流程动作失败或收到失败事件时直接将任务置为 `FAILED`，不得执行逆序补偿或回放已完成动作。

#### Scenario: 动作抛异常

- **WHEN** 流程动作执行抛出运行时异常且重试耗尽
- **THEN** 流程状态直接变为 `FAILED`，任务记录 `errorCode/errorReason`，不调用任何补偿动作

#### Scenario: 领域失败事件

- **WHEN** 流程收到 `BurnFailed`、`ScanFailed`、`MigrationFailed`、`DiscMoveFailed` 等失败事件
- **THEN** 流程直接收敛为 `FAILED`，不关闭盘匣、不送回源槽位、不收回抽片

### Requirement: 取消直接进入终态

系统 SHALL 在取消请求生效时直接将流程置为 `CANCELLED`，不得执行逆序补偿。

#### Scenario: 动作边界取消

- **WHEN** 在途动作完成时存在 `cancelRequested`
- **THEN** 流程直接进入 `CANCELLED`，不再推进后续动作

#### Scenario: 空闲状态取消

- **WHEN** 流程没有在途动作且收到取消请求
- **THEN** 流程立即进入 `CANCELLED`

### Requirement: 终态收敛保留最小资源处理

系统 SHALL 在失败、取消、完成和人工终态执行最小资源收敛：标记任务终态、释放设备执行权，并按光驱状态释放或标记光驱。

#### Scenario: 光驱内无盘

- **WHEN** 失败或取消时光驱 `currentDiscId` 为空
- **THEN** 释放光驱占用并释放设备执行权

#### Scenario: 光驱内有盘

- **WHEN** 失败或取消时光驱仍有盘
- **THEN** 保留光驱 `currentDiscId`，将光盘标记为异常暂态，并释放设备执行权等待人工处理

#### Scenario: 失败告警

- **WHEN** 任务以 `FAILED` 结束
- **THEN** 发送任务失败告警；取消和人工终态不发送失败告警

### Requirement: 未知动作结果转人工

系统 SHALL 在动作结果未知时保留 `MANUAL_REQUIRED`，并执行与失败相同的最小资源收敛，不得自动反向恢复。

#### Scenario: 启动恢复遇到在途动作

- **WHEN** 应用重启时流程存在非空 `inFlightAction`
- **THEN** 流程置为 `MANUAL_REQUIRED`，任务失败并释放执行权

#### Scenario: watchdog 超时

- **WHEN** 流程超过 `deadline`
- **THEN** watchdog 将流程置为 `MANUAL_REQUIRED`，不自动重放或回退动作

### Requirement: 取消、超时、重试与恢复保持可用

系统 SHALL 保留取消、超时、幂等动作重试和启动恢复能力；移除逆序补偿不得影响这些生命周期能力。

#### Scenario: 幂等动作重试

- **WHEN** 可重试动作失败且未达到 `maxRetries`
- **THEN** 流程在动作边界重试，不进入补偿路径

#### Scenario: 成功路径

- **WHEN** 流程正常完成
- **THEN** 任务置为 `SUCCESS`，流程实例终止，行为与移除补偿前一致

### Requirement: 补偿模型从运行时和查询中移除

系统 SHALL 不再持久化或返回补偿日志，也不得保留 `COMPENSATING` 生命周期状态。

#### Scenario: 查询流程实例

- **WHEN** 调用 `/api/process/query` 或 `/api/process/query/running`
- **THEN** 响应不包含 `compensationLog` 字段

#### Scenario: 持久化流程实例

- **WHEN** 流程实例写入 `process_instance`
- **THEN** 不写入补偿日志字段

### Requirement: 移除 Saga 遗留命名

系统 SHALL 将 `TaskDispatcher` 放在非 `saga` 包中，并删除空的 `case/saga` 目录。

#### Scenario: 包结构

- **WHEN** 查看任务派发器源码
- **THEN** 其包名为 `org.dxy.cases.dispatch`，不存在 `case/saga` 包

#### Scenario: 派发行为

- **WHEN** 任一 `*TaskCreatedEvent` 发布
- **THEN** `TaskDispatcher` 仍按原逻辑分配资源并启动 `TaskProcessManager`
