## ADDED Requirements

### Requirement: 每类长流程有独立聚合

系统 SHALL 为刻录、扫描、移盘、回迁和翻盘分别提供流程聚合：`Burn`、`Scan`、`Move`、`Fetch`、`Flip`。每个聚合 MUST 持有 `processId`、`taskId`、流程状态和该流程所需的业务字段。

#### Scenario: 创建刻录流程
- **WHEN** 刻录任务进入刻录结果阶段
- **THEN** 系统创建 `Burn` 聚合并关联 `taskId`、光盘、光驱和逻辑盘

#### Scenario: 创建移盘流程
- **WHEN** 任务需要执行一次物理移盘
- **THEN** 系统创建 `Move` 聚合，记录源位置、目标位置和机械手

### Requirement: 所有流程聚合使用统一流程表

系统 SHALL 将所有流程聚合持久化到同一张流程表，通过 `processType` 与 `processId` 区分不同类型和实例。

#### Scenario: 保存不同类型流程
- **WHEN** 同时存在 `Burn` 和 `Move` 流程
- **THEN** 两者写入同一流程表，并能按类型和 ID 分别读取

#### Scenario: 按任务查询流程
- **WHEN** 通过 `taskId` 查询流程
- **THEN** 系统返回该任务关联的 Burn/Scan/Move/Fetch/Flip 记录

### Requirement: 流程状态由聚合约束

系统 SHALL 在流程聚合内约束状态迁移：`RUNNING → SUCCESS/FAILED/UNKNOWN`，重复完成或失败回执 MUST 幂等。

#### Scenario: 重复成功回执
- **WHEN** 同一 `processId` 的移盘成功回执重复到达
- **THEN** 系统忽略重复回执，不重复推进流程或写位置

#### Scenario: 结果未知
- **WHEN** 设备回执表示结果未知
- **THEN** 流程标记为 `UNKNOWN`，由任务层转人工处理

### Requirement: 流程聚合不承担设备命令发布

系统 SHALL 让流程聚合只负责状态和业务规则；设备命令发布、位置换算和事务收口由应用层 executor 完成。

#### Scenario: 聚合与执行器分工
- **WHEN** 移盘流程启动
- **THEN** 聚合负责状态迁移，`MoveProcessExecutor` 负责持久化并发布设备命令
