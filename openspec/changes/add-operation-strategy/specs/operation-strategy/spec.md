# Spec Delta

## Purpose

定义可配置的作业策略：策略归属一个文件桶、绑定一个设备、固定一种光盘型号，并持有多个盘匣 ID；策略携带刻录、清理、回迁配置。逻辑盘只引用策略，策略在产生逻辑盘后永久冻结。

## ADDED Requirements

### Requirement: 策略归属文件桶
每个 `OperationStrategy` MUST 保存 `bucketId`，并保证一个文件桶最多绑定一个策略（1:1）。

#### Scenario: 为桶创建策略
- **WHEN** 操作人员为已存在的文件桶创建策略
- **THEN** 策略保存该 `bucketId`

#### Scenario: 桶已有策略
- **WHEN** 文件桶已绑定策略，再次为该桶创建策略
- **THEN** 系统拒绝创建并提示桶已绑定策略

#### Scenario: 桶不存在
- **WHEN** 创建策略时 `bucketId` 指向不存在的桶
- **THEN** 系统拒绝创建并返回明确错误

#### Scenario: 修改策略归属桶
- **WHEN** 操作人员尝试把已有策略改绑另一个桶
- **THEN** 系统没有该入口，`bucketId` 保持不变

### Requirement: 策略绑定设备、固定型号和至少一个盘匣
系统 SHALL 要求每个作业策略绑定一个设备、固定一个光盘型号，并在创建时至少绑定一个盘匣；策略创建后立即可用，不需要启用/停用状态。

#### Scenario: 创建有效策略
- **WHEN** 操作人员提交文件桶、设备、一个已登记的光盘型号和至少一个盘匣
- **THEN** 系统立即创建一个可用策略

#### Scenario: 缺少桶、设备、型号或盘匣
- **WHEN** 创建策略时缺少文件桶、设备、光盘型号或盘匣列表为空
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

### Requirement: 策略配置在产生逻辑盘后冻结
策略在其第一张逻辑盘创建之前 SHALL 允许任意修改；一旦存在引用该策略的逻辑盘，策略配置 MUST 永久冻结。

冻结字段包括：`bucketId`、`deviceId`、`discModel`、`magazineIds`、`burnPolicy`、`cleanPolicy`、`migrateReturnMode`。

#### Scenario: 尚未产生逻辑盘
- **WHEN** 策略没有任何逻辑盘，操作人员修改设备、型号、盘匣或模式
- **THEN** 系统允许保存新配置

#### Scenario: 已产生逻辑盘
- **WHEN** 策略已有至少一张逻辑盘，操作人员再次修改配置
- **THEN** 系统拒绝更新并提示“策略已产生逻辑盘，配置已冻结”

#### Scenario: 并发创建首张逻辑盘
- **WHEN** 更新策略与创建首张逻辑盘同时发生
- **THEN** 系统通过锁定策略行串行化两个操作，冻结规则仍然成立

#### Scenario: 需要新配置
- **WHEN** 策略已冻结但业务需要更换设备或型号
- **THEN** 操作人员创建新文件桶并在新桶下创建新策略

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

### Requirement: 逻辑盘只引用策略
`LogicalDisc` MUST 只保存 `strategyId`，不得保存 `deviceId`、`discModel`、`burnMode`、`cleanMode`、`migrateReturnMode` 等策略配置快照。

#### Scenario: 创建逻辑盘
- **WHEN** 文件进入某个桶并按策略创建逻辑盘
- **THEN** 逻辑盘只记录 `strategyId` 和推导出的容量

#### Scenario: 读取执行配置
- **WHEN** BURN 或 CLEAN 执行时需要设备、型号或模式
- **THEN** 系统通过逻辑盘 `strategyId` 读取策略

### Requirement: 逻辑盘生命周期状态

`LogicalDiscStatus` MUST 只包含 `OPEN`、`SEALED`、`COMPLETED` 三个状态；逻辑盘不保存刻录任务进度状态。

#### Scenario: 接收中
- **WHEN** 逻辑盘正在接收文件
- **THEN** 状态为 `OPEN`

#### Scenario: 容量满或人工结束
- **WHEN** 逻辑盘写满容量或人工结束接收
- **THEN** 状态变为 `SEALED`，数据冻结并等待刻录

#### Scenario: 刻录期间
- **WHEN** BURN 任务正在执行
- **THEN** 逻辑盘保持 `SEALED`，不进入刻录中状态

#### Scenario: 刻录成功
- **WHEN** BURN 任务成功并回写逻辑盘
- **THEN** 状态变为 `COMPLETED` 并发布完成事件

#### Scenario: 刻录失败
- **WHEN** BURN 任务失败或被取消
- **THEN** 逻辑盘保持 `SEALED`，允许后续换盘重试

### Requirement: 逻辑盘目标容量由策略型号推导
逻辑盘目标容量 SHALL 在创建时直接使用策略当前光盘型号的可写容量，并固化到逻辑盘。

#### Scenario: BD-R 25G 满盘容量
- **WHEN** 策略型号为 `BD_R_25G`（可写容量 22,000,000,000）
- **THEN** 新逻辑盘的目标容量为 22,000,000,000 字节

#### Scenario: 策略冻结后的容量
- **WHEN** 逻辑盘创建后策略被冻结
- **THEN** 逻辑盘继续使用创建时固化的容量
