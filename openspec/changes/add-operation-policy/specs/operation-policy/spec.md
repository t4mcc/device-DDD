## ADDED Requirements

### Requirement: 策略配置实体承载业务执行策略

系统 SHALL 用 `OperationPolicy` 实体承载刻录、清理、回迁的执行模式与光盘类型。策略 MUST 包含 `policyId`、`name`、`burnMode`、`cleanMode`、`migrateMode`、`discType` 和 `enabled` 状态。

#### Scenario: 创建策略
- **WHEN** 客户端提交策略名称、刻录模式、清理模式、回迁模式和光盘类型
- **THEN** 系统创建策略并返回 `policyId`，默认启用

#### Scenario: 缺少必要模式
- **WHEN** 客户端未提供刻录模式、清理模式、回迁模式或光盘类型
- **THEN** 系统拒绝创建策略并返回错误信息

### Requirement: 模式取值必须合法

系统 SHALL 限制策略模式取值：`burnMode` 为 `MANUAL`、`FULL_DISC`、`SCHEDULED` 之一；`cleanMode` 为 `MANUAL`、`AFTER_BURN`、`SCHEDULED` 之一；`migrateMode` 为 `MANUAL`、`SCHEDULED` 之一。

#### Scenario: 非法刻录模式
- **WHEN** 客户端提交不在枚举内的刻录模式
- **THEN** 系统拒绝请求

#### Scenario: 非法清理模式
- **WHEN** 客户端提交不在枚举内的清理模式
- **THEN** 系统拒绝请求

### Requirement: 策略可持久化、查询与更新

系统 SHALL 持久化策略，并提供按 ID 查询、列表查询与更新接口。查询 MUST NOT 改变策略状态。

#### Scenario: 查询策略
- **WHEN** 客户端按 `policyId` 查询
- **THEN** 系统返回策略的刻录/清理/回迁模式与光盘类型

#### Scenario: 更新策略模式
- **WHEN** 客户端更新某策略的清理模式为 `AFTER_BURN`
- **THEN** 系统保存更新，后续清理决策按新策略执行

### Requirement: 按刻录模式决策触发刻录

系统 SHALL 按策略的 `burnMode` 决定是否自动触发 `BURN`：`MANUAL` 不自动触发；`FULL_DISC` 在逻辑盘满盘时自动触发；`SCHEDULED` 按定时自动触发。

#### Scenario: 手动刻录
- **WHEN** 策略刻录模式为 `MANUAL`
- **THEN** 系统不因逻辑盘满盘或定时而自动创建 `BURN` 任务

#### Scenario: 满盘刻录
- **WHEN** 策略刻录模式为 `FULL_DISC` 且逻辑盘进入满盘
- **THEN** 系统自动创建 `BURN` 任务

#### Scenario: 定时刻录
- **WHEN** 策略刻录模式为 `SCHEDULED` 且到达定时点
- **THEN** 系统自动创建 `BURN` 任务

### Requirement: 按清理模式决策触发清理

系统 SHALL 按策略的 `cleanMode` 决定是否自动触发 `CLEAN`：`MANUAL` 不自动清理；`AFTER_BURN` 在刻录完成后自动清理；`SCHEDULED` 按定时自动清理。

#### Scenario: 手动清理
- **WHEN** 策略清理模式为 `MANUAL`
- **THEN** 系统不自动创建 `CLEAN` 任务

#### Scenario: 刻录完成清理
- **WHEN** 策略清理模式为 `AFTER_BURN` 且 `BURN` 任务成功完成
- **THEN** 系统自动创建对应文件的 `CLEAN` 任务

#### Scenario: 定时清理
- **WHEN** 策略清理模式为 `SCHEDULED` 且到达定时点
- **THEN** 系统自动创建 `CLEAN` 任务

### Requirement: 按回迁模式决策触发回迁

系统 SHALL 按策略的 `migrateMode` 决定回迁：`MANUAL` 不自动回迁；`SCHEDULED` 按定时自动触发 `MIGRATE`。

#### Scenario: 手动回迁
- **WHEN** 策略回迁模式为 `MANUAL`
- **THEN** 系统不自动创建 `MIGRATE` 任务

#### Scenario: 定时回迁
- **WHEN** 策略回迁模式为 `SCHEDULED` 且到达定时点
- **THEN** 系统自动创建 `MIGRATE` 任务

### Requirement: 光盘类型用于刻录选盘

系统 SHALL 在刻录选盘时使用策略的 `discType` 约束可选物理光盘类型；无匹配类型的光盘 MUST NOT 被选中。

#### Scenario: 按类型选盘
- **WHEN** 策略指定光盘类型为某类型且该类型存在可用光盘
- **THEN** 系统从该类型可用光盘中选择刻录盘

#### Scenario: 无匹配类型
- **WHEN** 策略指定的光盘类型没有可用光盘
- **THEN** 系统不刻录并等待或记录资源不足

### Requirement: 停用策略不驱动自动业务

系统 SHALL 在策略 `enabled=false` 时不按其模式自动触发刻录、清理或回迁。

#### Scenario: 停用策略
- **WHEN** 策略被停用
- **THEN** 系统不执行该策略的自动触发规则
