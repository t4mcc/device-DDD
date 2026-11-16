# Design

## Context

当前文件归档由应用用例协调 Bucket、OperationStrategy、File、FileBlock 和 LogicalDisc 的仓储操作，领域服务负责逻辑盘选择与块位置分配。现有分配规则已经使用对齐后的块容量并支持精确搜索，但归档幂等、搜索算法、分配结果表达和跨聚合一致性仍需要收敛。详见 `proposal.md`。

## Goals

- 保证同一 `fileId` 在重复和并发消息下只产生一次有效归档副作用。
- 保持领域层不依赖仓储、Spring 或消息组件。
- 将装箱求解算法与分配流程拆开，优先填满已有 OPEN 逻辑盘，避免只有满盘才刻录时产生无法利用的碎片。
- 让跨盘状态和跨盘索引都基于真实 `BlockLocation`。
- 明确异常类别，并保持现有消息格式、HTTP API 和数据库结构不变。

## Non-Goals

- 不修改 RabbitMQ 消息格式、HTTP API 或数据库表结构。
- 不引入分布式锁服务或新的基础设施依赖。
- 不改变 LogicalDisc 的三种状态模型和现有策略级锁语义。
- 不把 FileBlock 重新收编为 File 聚合内部实体。

## Decisions

### Application orchestration

`IngestLogicalDiscFileUseCaseImpl` 保留事务、仓储和外部副作用编排职责：

1. 对 `fileId` 执行可并发安全的幂等读取/保护。
2. 解析并锁定策略，再锁定策略下全部 OPEN LogicalDisc。
3. 创建本次请求的 FileBlock 对象。
4. 调用领域分配服务，传入已锁定候选盘和新盘容量/创建回调。
5. 在一个事务中保存 LogicalDisc、File、FileBlock 和跨盘关系。
6. 仅在事务提交后发布逻辑盘事件。

数据库唯一约束仍作为最终一致性保护；如果并发竞争由唯一约束拒绝，应用层应将重复内容重新读取并按幂等结果处理，而不是重复分配或发布事件。

### Idempotency and block comparison

已存在 File 时，应用层按 `blockId` 建立索引比较块集合，比较块 ID、原始大小和路径。比较逻辑不使用列表位置。对于相同内容的已归档文件直接结束；对于不同内容抛出明确的幂等冲突业务异常。

并发保护优先复用现有数据库事务和锁模型：对 File 的存在性读取使用可获得的行锁/唯一键保护，并确保 File 保存与容量分配在同一事务中。由于不改变表结构，代码必须兼容现有唯一键和仓储实现。

### Solver extraction

新增领域内部的 `LogicalDiscPackingSolver` 抽象，输入为：

- 已锁定 OPEN 盘的剩余容量和稳定身份；
- 新盘容量；
- 每个 FileBlock 的 64KB 对齐占用。

输出为纯计划对象，不创建聚合、不访问仓储、不写入 BlockLocation。求解器内部可以先使用 BFD 产生上界，再使用分支限界/精确搜索确认最少盘数；搜索预算耗尽时抛出独立的预算异常。

`LogicalDiscAllocationService` 负责业务流程：整文件单盘优先、调用 solver、将计划物化为实际逻辑盘、调用聚合记录空间并生成 BlockLocation。新盘只在最终计划选中时通过应用上下文创建，未选中的虚拟盘不得持久化。

### Allocation result boundary

分配结果表达领域事实，而不是“哪些对象需要保存”的持久化提示。结果应包含：

- 每个 FileBlock 的实际逻辑盘和位置；
- 实际使用的 LogicalDisc 集合或稳定 ID；
- 从实际位置推导的 `crossDisc`。

应用层根据结果决定保存哪些变更聚合和是否保存跨盘索引。若保留兼容字段，应确保它们由同一组实际块位置派生，避免 `changedDiscs`、`usedDiscs` 和跨盘标志分别计算。

### Aggregate and transaction boundary

LogicalDisc 只保证自身容量、文件计数、状态迁移和封盘事件不变量，不负责选择其他盘，也不持有 File 或 FileBlock。跨多个 LogicalDisc 的文件分配是领域服务执行、应用事务提交的跨聚合用例。

应用层必须在同一事务中保存所有聚合及映射，且保持策略锁和 LogicalDisc 行锁直到提交。领域服务只接收 `LogicalDiscAllocationContext`，不注入任何仓储或事务对象。

### Error mapping

至少区分以下领域错误语义：

- 容量不足或单块超容量；
- 搜索预算耗尽；
- 同一 fileId 内容冲突；
- 并发/唯一键冲突。

领域异常直接向上层传播，不在应用层重复包装为同一类错误。现有接口兼容层可将新异常映射到既有错误响应，但日志和内部语义必须保留区别。

## Verification

- 求解器测试：整文件单盘、对齐容量、最少盘数、旧盘平局优先、超大块和预算耗尽。
- 幂等测试：相同块不同顺序、缺块/多块、并发相同 fileId、相同 ID 不同内容。
- 集成事务测试：保存任一阶段失败时 LogicalDisc、File、FileBlock 和跨盘关系全部回滚；提交后才发布事件。
- 编译与 OpenSpec 严格校验按仓库指南执行；除非明确要求，不运行完整测试套件。
