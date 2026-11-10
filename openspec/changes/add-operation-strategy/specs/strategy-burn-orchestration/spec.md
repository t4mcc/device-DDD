# Spec Delta

## Purpose

定义策略驱动的刻录行为：手动、满盘、定时刻录三种模式，以及按策略设备、绑定盘匣列表和光盘型号选择物理光盘。

## ADDED Requirements

### Requirement: 手动刻录模式
当刻录策略为 `MANUAL` 时，系统 MUST NOT 因逻辑盘封盘而自动创建 BURN 任务。

#### Scenario: 封盘不自动刻录
- **WHEN** 逻辑盘进入 `SEALED`，且策略为 `MANUAL`
- **THEN** 系统不创建 BURN 任务，逻辑盘保持待刻录

#### Scenario: 人工触发刻录
- **WHEN** 操作人员对 `SEALED` 逻辑盘显式发起刻录
- **THEN** 系统按策略绑定的设备和型号创建 BURN 任务

### Requirement: 满盘自动刻录模式
当刻录策略为 `ON_FULL` 时，逻辑盘封盘后系统 SHALL 自动创建 BURN 任务；刻录期间逻辑盘保持 `SEALED`。

#### Scenario: 封盘后自动创建
- **WHEN** 逻辑盘进入 `SEALED`，且策略为 `ON_FULL`
- **THEN** 系统为逻辑盘创建 BURN 任务，逻辑盘仍保持 `SEALED`

#### Scenario: 无可用资源时等待
- **WHEN** 逻辑盘已封盘但策略绑定的盘匣列表中没有可用光盘或光驱
- **THEN** 逻辑盘保持 `SEALED`，系统等待资源恢复后重试

#### Scenario: 刻录成功
- **WHEN** BURN 任务成功完成
- **THEN** 应用层调用 `markCompleted()`，逻辑盘进入 `COMPLETED`

#### Scenario: 刻录失败后重试
- **WHEN** BURN 任务失败或取消
- **THEN** 逻辑盘保持 `SEALED`，后续可选择另一张可用光盘并以新的幂等键重试

### Requirement: 定时刻录模式
当刻录策略为 `SCHEDULED` 时，系统 SHALL 在 cron 到期时扫描该策略下待刻录的逻辑盘并创建 BURN 任务。

#### Scenario: cron 到期触发
- **WHEN** 策略的刻录 cron 到期且存在 `FULL` 逻辑盘
- **THEN** 系统为符合条件的逻辑盘创建 BURN 任务

#### Scenario: 上一轮仍在执行
- **WHEN** 刻录 cron 到期但该策略上一轮自动刻录仍在执行
- **THEN** 本次触发跳过，不重复创建任务

### Requirement: 按策略范围选择光盘
自动创建 BURN 时，系统 MUST 只从策略绑定的设备、当前绑定盘匣列表和固定光盘型号中选择状态可用且剩余可写容量足够的物理光盘。

#### Scenario: 选择绑定盘匣中的同型号光盘
- **WHEN** 策略绑定设备 D、盘匣 M1/M2、型号 BD_R_25G，且 M1 中存在可用 BD_R_25G 光盘
- **THEN** 系统只能从 M1/M2 中满足容量条件的 BD_R_25G 光盘里选择

#### Scenario: 型号不匹配
- **WHEN** 盘匣中存在其他型号光盘但没有策略指定型号
- **THEN** 系统不选择其他型号，逻辑盘继续等待

#### Scenario: 剩余容量不足
- **WHEN** 可用光盘的实际可写容量减去已写入空间小于逻辑盘已用空间
- **THEN** 系统不选择该光盘

### Requirement: 自动刻录幂等
同一逻辑盘与同一物理光盘组合的自动刻录请求 MUST 使用稳定幂等键 `strategy-burn:<logicalDiscId>:<discId>`，重复事件或巡检不得创建重复 BURN 任务。

#### Scenario: 重复封盘事件
- **WHEN** 同一逻辑盘重复收到封盘或巡检触发
- **THEN** 系统返回已有 BURN 任务或保持等待，不创建第二个任务

#### Scenario: 换盘重试
- **WHEN** 上一次 BURN 任务失败且调度器选择另一张物理光盘
- **THEN** 新组合使用新的幂等键创建任务，不会复用失败任务

### Requirement: 刻录任务仍由统一调度器执行
策略驱动的刻录 SHALL 通过统一任务创建入口创建 BURN 任务，由统一调度器按设备串行执行，不得绕过任务模型直接调用硬件。

#### Scenario: 策略创建任务
- **WHEN** 策略决定创建 BURN
- **THEN** 系统创建标准 BURN 任务并交给现有设备调度流程执行
