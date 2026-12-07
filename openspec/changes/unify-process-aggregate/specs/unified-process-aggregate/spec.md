## ADDED Requirements

### Requirement: 通用流程聚合统一身份与生命周期

系统 SHALL 提供单一的 `Process` 流程聚合，持有 `processId`、`taskId`、`spec`、`status` 与 `attemptCount`；聚合本身 MUST NOT 重复声明各流程类型专属的业务字段。

#### Scenario: 创建刻录流程

- **WHEN** 刻录任务进入流程执行
- **THEN** 系统创建 `Process`，分配唯一 `ProcessId`，`spec` 为 `BurnProcessSpec`
- **AND** 初始状态为 `RUNNING`

#### Scenario: 还原已有流程

- **WHEN** 从 `process_record` 读取一条流程记录
- **THEN** 系统按 `process_type` 构造对应 `ProcessSpec`
- **AND** 保留持久化的 `status` 与 `attemptCount`

### Requirement: 流程规格表达类型差异

系统 SHALL 使用 sealed `ProcessSpec`，且只允许 `BurnProcessSpec`、`ScanProcessSpec`、`MoveProcessSpec`、`FetchProcessSpec`、`FlipProcessSpec` 实现。每个规格 MUST 提供 `type()` 并返回对应的 `ProcessType`。

#### Scenario: 刻录规格

- **WHEN** `Process` 的 `spec` 为 `BurnProcessSpec`
- **THEN** `getProcessType()` 返回 `BURN`

#### Scenario: 移盘规格

- **WHEN** `Process` 的 `spec` 为 `MoveProcessSpec`
- **THEN** 流程类型为 `MOVE`
- **AND** 光盘、设备、源位置、目标位置从规格读取

#### Scenario: 未知规格

- **WHEN** 开发者尝试新增未列入 `permits` 的规格实现
- **THEN** 编译失败，系统不会产生未知流程类型

### Requirement: 流程状态迁移由聚合约束

系统 SHALL 在 `Process` 内集中约束状态迁移。重复的同状态终态回执 MUST 幂等，冲突的终态迁移 MUST 被拒绝。

#### Scenario: 完成流程

- **WHEN** 流程状态为 `RUNNING` 且收到完成
- **THEN** 状态变为 `COMPLETED`

#### Scenario: 重复完成

- **WHEN** 流程状态已为 `COMPLETED` 且再次收到完成
- **THEN** 状态保持 `COMPLETED`，不抛异常，也不重复写业务结果

#### Scenario: 完成后失败

- **WHEN** 流程状态已为 `COMPLETED` 且收到失败
- **THEN** 系统拒绝迁移并抛出领域异常

#### Scenario: 结果未知

- **WHEN** 流程状态为 `RUNNING` 且设备结果未知
- **THEN** 状态变为 `UNKNOWN`

#### Scenario: 转人工

- **WHEN** 流程状态为 `RUNNING` 或 `UNKNOWN` 且需要人工确认
- **THEN** 状态可迁移为 `MANUAL_REQUIRED`
- **AND** 重复调用保持幂等

### Requirement: 单表持久化与规格往返映射

系统 SHALL 使用一个 `ProcessRepository.save(Process)` 和一个 `ProcessConverter` 将任意流程写入或读出 `process_record`；MUST NOT 按流程类型提供多个 `save` 重载。

#### Scenario: 保存刻录流程

- **WHEN** 保存 `spec` 为 `BurnProcessSpec` 的 `Process`
- **THEN** 系统写入 `process_record`，`process_type` 为 `BURN`
- **AND** 写入光盘、光驱、逻辑盘对应的业务列

#### Scenario: 读取移盘流程

- **WHEN** 从 `process_record` 读取 `process_type` 为 `MOVE` 的记录
- **THEN** 系统还原 `MoveProcessSpec` 与 `Process` 状态

#### Scenario: 新增流程类型

- **WHEN** 新增一个 `ProcessSpec` 与对应 `ProcessType`
- **THEN** 只需扩展规格和映射分支，不新增聚合、ID 或仓储重载

### Requirement: 应用层依赖通用流程聚合

Burn/Scan/Move/Fetch 的 manager 与 finalizer SHALL 通过 `Process` 和对应 `ProcessSpec` 读写流程；MUST NOT 继续依赖 `Burn`/`Scan`/`Move`/`Fetch`/`Flip` 聚合类型。

#### Scenario: 刻录 manager 创建流程

- **WHEN** `BurnProcessManager` 启动刻录流程
- **THEN** 使用 `BurnProcessSpec` 创建 `Process` 并保存

#### Scenario: 移盘 manager 创建流程

- **WHEN** `MoveProcessManager` 启动移盘流程
- **THEN** 使用 `MoveProcessSpec` 创建 `Process` 并保存

#### Scenario: 终结流程

- **WHEN** finalizer 完成或失败流程
- **THEN** 调用 `Process` 的状态方法并保存
- **AND** 不直接修改 `ProcessPO` 状态

### Requirement: 移除按类型拆分的流程聚合

系统 SHALL 删除 `Burn`、`Scan`、`Move`、`Fetch`、`Flip` 五个流程聚合及 `BurnId`、`ScanId`、`MoveId`、`FetchId`、`FlipId`；流程类型只由 `ProcessSpec` 与 `ProcessType` 表达。

#### Scenario: 领域层只保留通用流程聚合

- **WHEN** 检查领域层流程包
- **THEN** 只存在 `Process` 聚合，不存在五类流程聚合类

#### Scenario: 流程标识统一

- **WHEN** 创建任意类型的流程
- **THEN** 使用 `ProcessId`，不使用五个按类型拆分的流程 ID
