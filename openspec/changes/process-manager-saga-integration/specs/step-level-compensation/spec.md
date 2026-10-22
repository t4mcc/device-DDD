## ADDED Requirements

### Requirement: 可补偿动作登记

系统 SHALL 仅把具有物理副作用、且可逆向执行的动作登记为可补偿动作。

#### Scenario: 记录已完成的可补偿动作

- **WHEN** `PICK_DISC`、`CARRY_TO_TARGET`、`EJECT_TRAY`、`PLACE_DISC` 等动作成功完成
- **THEN** 该动作连同其上下文写入流程实例的补偿日志

#### Scenario: 纯定位/锁动作不记录

- **WHEN** `ACQUIRE_LOCK`、`ROTATE_TO_SOURCE`、`CLOSE_SOURCE` 等无逆向必要的动作完成
- **THEN** 不写入补偿日志

### Requirement: 逆序补偿

系统 SHALL 在流程失败时按补偿日志的逆序执行补偿动作，且每个补偿动作必须幂等。

#### Scenario: 失败触发逆序补偿

- **WHEN** 某动作失败且补偿日志非空
- **THEN** 实例进入 `COMPENSATING`，按后进先出顺序执行补偿动作

#### Scenario: 补偿已部分完成

- **WHEN** 某个补偿动作发现目标状态已恢复（例如盘匣已关闭）
- **THEN** 跳过该补偿并继续下一个，不视为失败

### Requirement: 补偿失败转人工

系统 SHALL 在任一补偿动作失败时停止自动恢复，转入人工处理。

#### Scenario: 补偿动作失败

- **WHEN** 补偿动作返回失败或抛异常
- **THEN** 实例标记 `MANUAL_REQUIRED`，保留失败补偿与原因，不再自动重试

### Requirement: CompensationPolicy 内的统一扫尾

系统 SHALL 由 `CompensationPolicy` 在同一次 `compensate(...)` 调用内，先按逆序执行步骤级补偿，再执行统一扫尾（释放设备执行权、标记任务失败、告警）。

#### Scenario: 补偿成功后扫尾

- **WHEN** 所有补偿动作成功
- **THEN** `CompensationPolicy` 释放设备执行权，任务标记 FAILED，发出 `TASK_FAILED` 告警

#### Scenario: 补偿失败后扫尾

- **WHEN** 存在未完成的补偿
- **THEN** 仍释放执行权，实例保持 `MANUAL_REQUIRED`，告警包含未完成补偿信息

#### Scenario: 单次调用完成补偿与扫尾

- **WHEN** PM 因动作失败调用 `CompensationPolicy.compensate(...)`
- **THEN** 步骤级补偿与扫尾在同一次调用内完成，PM 不再调用第二个补偿协作者

### Requirement: PM 持有 CompensationPolicy

系统 SHALL 由 Process Manager 作为唯一编排者持有 `CompensationPolicy`；不得存在与 PM 平级的 Saga 编排类或第二套流程状态。

#### Scenario: 注册表查找补偿

- **WHEN** PM 需要补偿某个已完成动作
- **THEN** PM 调用其持有的 `CompensationPolicy`，由后者通过 `CompensationRegistry` 查找 `CompensationAction` 并执行

#### Scenario: 不存在平级 Saga 类

- **WHEN** 流程失败需要补偿
- **THEN** 只由 PM 调用 `CompensationPolicy`，不创建/委托给独立的 Saga 编排器

#### Scenario: 未注册补偿的动作

- **WHEN** 失败动作没有对应补偿实现
- **THEN** 跳过该动作的逆向执行，仅执行跨切面扫尾

### Requirement: MOVE 补偿语义

系统 SHALL 为装盘流程提供与物理状态一致的逆向语义。

#### Scenario: 取盘后失败

- **WHEN** 已取盘、尚未放入光驱时失败
- **THEN** 补偿应把光盘送回源槽位并关闭盘匣

#### Scenario: 弹片后失败

- **WHEN** 光驱抽片已弹出但放盘未完成
- **THEN** 补偿应收回抽片，避免抽片长期暴露

#### Scenario: 放盘结果不确定

- **WHEN** 放盘动作失败且无法确认光盘在光驱内
- **THEN** 光盘标记为异常暂态，等待人工恢复，不盲目重试

### Requirement: Transfer 补偿语义

系统 SHALL 为 BURN/SCAN/MIGRATE 的装载、执行与归还阶段提供逆向补偿。

#### Scenario: 装载阶段失败

- **WHEN** 取盘、移动到光驱或放盘阶段失败
- **THEN** 补偿按逆序关闭盘匣、把光盘送回源槽位，并收回已弹出的抽片

#### Scenario: 执行阶段失败

- **WHEN** BURN/SCAN/MIGRATE 返回失败
- **THEN** 补偿回收光驱内的光盘并送回源槽位，任务标记 FAILED

#### Scenario: 归还阶段失败

- **WHEN** 归还光驱/盘匣阶段失败
- **THEN** 尽量收回抽片、关闭已打开的盘匣；无法安全恢复时转 `MANUAL_REQUIRED`
