# Spec Delta

## Purpose

定义文件归档在重复消息、并发请求、块顺序变化、跨逻辑盘分配和异常场景下的可观察行为，并明确应用层事务与领域分配规则的边界。

## ADDED Requirements

### Requirement: Concurrent file-id idempotency

系统 MUST 对同一 `fileId` 的并发归档请求提供原子幂等语义。对于内容相同的重复请求，系统 MUST 最终只产生一份文件记录、一组文件块分配和一次对应的归档副作用；重复请求不得再次占用逻辑盘容量或重复发布逻辑盘状态事件。

#### Scenario: Duplicate request after successful archive

- **WHEN** 一个 `fileId` 已经成功归档，随后收到内容相同的归档请求
- **THEN** 系统 MUST 将其作为幂等重复请求处理，不得创建新的 File、FileBlock 或逻辑盘容量占用

#### Scenario: Concurrent identical requests

- **WHEN** 两个相同 `fileId` 的内容相同请求同时开始归档
- **THEN** 至多一个请求 MUST 执行实际分配和持久化，另一个请求 MUST 等待、识别已存在结果或以等价幂等结果结束

#### Scenario: Same file-id with different content

- **WHEN** 一个 `fileId` 已存在，但新请求的文件块身份、大小或路径与已保存内容不一致
- **THEN** 系统 MUST 拒绝该请求，并不得改变已有文件、文件块或逻辑盘分配

### Requirement: Order-independent block comparison

系统 MUST 按 `blockId` 匹配已保存和新请求中的 FileBlock，并比较每个块的身份、大小和路径；比较结果 MUST 不依赖两组块的列表顺序。

#### Scenario: Same blocks in different order

- **WHEN** 已保存块集合与新请求包含相同块，但排列顺序不同
- **THEN** 系统 MUST 判定内容一致并按幂等重复请求处理

#### Scenario: Missing or extra block

- **WHEN** 两组块的 `blockId` 集合不同
- **THEN** 系统 MUST 判定内容不一致并拒绝重复归档

### Requirement: Allocation result and cross-disc state

文件归档分配 MUST 为每个 FileBlock 生成不可拆分的 `BlockLocation`，且每个位置 MUST 指向一个实际承载该块的逻辑盘。文件是否跨盘 MUST 从实际块位置涉及的不同逻辑盘数量推导，而不是由原始文件大小或输入顺序推断。

#### Scenario: Single-disc allocation

- **WHEN** 全部 FileBlock 的实际位置指向同一个逻辑盘
- **THEN** 文件 MUST 被标记为非跨盘文件，且不得创建跨盘索引关系

#### Scenario: Cross-disc allocation

- **WHEN** FileBlock 的实际位置涉及两个或更多不同逻辑盘
- **THEN** 文件 MUST 被标记为跨盘文件，并为实际涉及的逻辑盘建立跨盘关系

#### Scenario: Block exceeds disc capacity

- **WHEN** 任一 FileBlock 的 64KB 对齐占用超过可创建逻辑盘容量
- **THEN** 系统 MUST 以容量业务异常拒绝归档，且不得持久化部分分配

### Requirement: Existing-disc utilization allocation solver semantics

分配 MUST 在满足所有块不可拆分和容量约束的方案中优先填充已有 OPEN 逻辑盘，最小化分配后已有 OPEN 逻辑盘的剩余容量；在已有盘剩余容量相同时 MUST 优先减少新建逻辑盘数量，再比较实际使用逻辑盘数量和剩余容量。一个 FileBlock 不得拆分，但同一文件的不同 FileBlock MAY 分配到不同逻辑盘。

系统 MAY 使用 BFD 生成候选方案，但 BFD 结果本身 MUST NOT 被宣称为全局最少盘数。需要最优保证时 MUST 使用精确求解或有明确边界的确认搜索。

#### Scenario: Existing-disc utilization wins over a new full disc

- **WHEN** 已有 OPEN 逻辑盘剩余 4GB，待归档文件包含两个各 4GB 的不可拆分 FileBlock，且新盘容量为 20GB
- **THEN** 系统 MUST 将一个 FileBlock 放入已有盘、另一个 FileBlock 放入新盘，不得因为新盘可以容纳整个文件而跳过已有盘

#### Scenario: New discs are considered after filling existing discs

- **WHEN** 已有 OPEN 逻辑盘仍有可用空间但无法容纳整个文件
- **THEN** 系统 MUST 先使用已有盘可容纳的 FileBlock，再创建新盘承载剩余 FileBlock

#### Scenario: Search budget exceeded

- **WHEN** 精确求解超过配置的搜索预算，且尚未确认可行的最优方案
- **THEN** 系统 MUST 抛出可识别的搜索预算异常，不得将其报告为容量不足，也不得静默降级为未经确认的非最优方案

### Requirement: Cross-aggregate transactional consistency

一次文件归档涉及的 File、FileBlock、LogicalDisc 和跨盘关系 MUST 在同一应用事务中完成持久化。策略级锁和 OPEN 逻辑盘行锁 MUST 在分配期间保持有效；任一步骤失败时，所有本次归档产生的聚合和映射变更 MUST 回滚。

领域分配服务 MUST 不访问仓储、消息组件或 Spring 事务设施；它只能依据应用层提供的已锁定候选盘和新盘创建上下文进行分配。

#### Scenario: Persistence failure after allocation

- **WHEN** 逻辑盘已在内存中分配，但 File、FileBlock 或跨盘关系保存失败
- **THEN** 系统 MUST 回滚本次逻辑盘容量、文件、文件块和跨盘关系的持久化结果

#### Scenario: Events after commit

- **WHEN** 归档事务成功提交
- **THEN** 逻辑盘领域事件 MUST 在提交后发布；事务回滚时不得发布本次归档的成功事件

### Requirement: Distinct allocation failure semantics

系统 MUST 区分容量不足、并发冲突、重复内容不一致和搜索预算超限。调用方不得通过统一的“容量不足”语义掩盖搜索预算耗尽或并发幂等冲突。

#### Scenario: No feasible packing

- **WHEN** 所有候选已有盘和可创建新盘都无法容纳全部 FileBlock
- **THEN** 系统 MUST 返回容量业务异常，且不得创建未被使用的逻辑盘
