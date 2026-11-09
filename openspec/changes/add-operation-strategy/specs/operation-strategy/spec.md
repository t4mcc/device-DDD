# Spec Delta

## Purpose

定义可配置的作业策略：策略绑定一个设备、固定一种光盘型号，并持有多个盘匣 ID；策略携带刻录、清理、回迁配置。逻辑盘在创建时快照策略，后续策略修改不影响在途业务。

## ADDED Requirements

### Requirement: 策略绑定设备、固定型号和至少一个盘匣
系统 SHALL 要求每个作业策略绑定一个设备、固定一个光盘型号，并在创建时至少绑定一个盘匣；策略创建后立即可用，不需要启用/停用状态。

#### Scenario: 创建有效策略
- **WHEN** 操作人员提交设备、一个已登记的光盘型号和至少一个盘匣
- **THEN** 系统立即创建一个可用策略

#### Scenario: 缺少设备、型号或盘匣
- **WHEN** 创建策略时缺少设备、光盘型号或盘匣列表为空
- **THEN** 系统拒绝创建并返回明确错误

### Requirement: 策略与盘匣多对多绑定
`OperationStrategy` SHALL 持有盘匣 ID 集合；一个策略可以绑定多个盘匣，一个盘匣也可以被多个策略绑定，且策略必须至少保留一个盘匣。

#### Scenario: 绑定多个盘匣
- **WHEN** 操作人员给同一策略依次绑定同一设备下的两个盘匣
- **THEN** 两个绑定关系都保存成功

#### Scenario: 盘匣被多个策略绑定
- **WHEN** 一个盘匣已被策略 A 绑定，再绑定到策略 B
- **THEN** 绑定成功，不要求盘匣排他

#### Scenario: 跨设备绑定
- **WHEN** 绑定时策略和盘匣不属于同一设备
- **THEN** 系统拒绝绑定并返回明确错误

#### Scenario: 更新时提交空盘匣集合
- **WHEN** 编辑策略时提交空的盘匣集合
- **THEN** 系统拒绝更新并保留原盘匣集合

### Requirement: 刻录策略模式
刻录策略 SHALL 只能是 `MANUAL`、`ON_FULL` 或 `SCHEDULED`；`SCHEDULED` 模式 MUST 配置合法的 cron 表达式。

#### Scenario: 满盘刻录模式
- **WHEN** 刻录策略选择 `ON_FULL` 且不配置 cron
- **THEN** 系统接受该策略

#### Scenario: 定时刻录缺少 cron
- **WHEN** 刻录策略选择 `SCHEDULED` 但 cron 为空或非法
- **THEN** 系统拒绝保存策略

### Requirement: 清理策略模式
清理策略 SHALL 只能是 `MANUAL`、`AFTER_BURN` 或 `SCHEDULED`；`SCHEDULED` 模式 MUST 配置合法的 cron 表达式。

#### Scenario: 刻录后清理
- **WHEN** 清理策略选择 `AFTER_BURN`
- **THEN** 系统在 BURN 成功后按清理策略触发清理

#### Scenario: 定时清理缺少 cron
- **WHEN** 清理策略选择 `SCHEDULED` 但 cron 为空或非法
- **THEN** 系统拒绝保存策略

### Requirement: 回迁还盘模式
回迁策略 SHALL 只能是 `RETURN_DISC` 或 `KEEP_DISC`。

#### Scenario: 回迁后还盘
- **WHEN** 回迁策略为 `RETURN_DISC`
- **THEN** 回迁完成后光盘返回原盘匣槽位

#### Scenario: 回迁后不还盘
- **WHEN** 回迁策略为 `KEEP_DISC`
- **THEN** 回迁完成后光盘保留在光驱中

### Requirement: 逻辑盘创建时快照策略
系统 SHALL 在创建逻辑盘时快照策略的设备、光盘型号、目标容量、刻录模式、清理模式和回迁模式。

#### Scenario: 修改策略不影响在途逻辑盘
- **WHEN** 逻辑盘创建后操作人员修改了策略的光盘型号或模式
- **THEN** 该逻辑盘继续使用创建时的快照，新逻辑盘才使用新配置

#### Scenario: 快照包含型号和容量
- **WHEN** 使用固定型号 `BD_R_25G` 的策略创建逻辑盘
- **THEN** 逻辑盘快照包含该型号及其目标容量

### Requirement: 逻辑盘目标容量由策略型号推导
逻辑盘目标容量 SHALL 直接使用策略快照中的光盘型号可写容量，不得再使用全局物理容量配置作为该策略的满盘口径。

#### Scenario: BD-R 25G 满盘容量
- **WHEN** 策略型号为 `BD_R_25G`（可写容量 22,000,000,000）
- **THEN** 新逻辑盘的目标容量为 22,000,000,000 字节
