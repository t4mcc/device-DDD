# Tasks

## Domain allocation boundaries

- [x] 定义容量不足、搜索预算耗尽、幂等内容冲突和并发冲突的明确领域异常语义，并保持现有异常约定。
- [x] 提取纯领域 `LogicalDiscPackingSolver` 和计划模型，输入对齐后的 FileBlock 容量，输出不依赖持久化的装箱计划。
- [x] 将 BFD 作为候选上界生成器，并让精确/有界搜索确认最少盘数；搜索预算耗尽时抛出独立异常。
- [x] 重构 `LogicalDiscAllocationServiceImpl`，只负责单盘优先、solver 调用、计划物化、BlockLocation 生成和 LogicalDisc 自身空间变更。
- [x] 调整分配结果模型，使其表达实际块位置、实际使用盘和从位置推导的跨盘状态，移除或隔离持久化导向的冗余字段。
- [x] 确认 LogicalDisc 聚合只维护自身容量和生命周期不变量，并明确跨聚合分配由应用事务保证。

## Archive application orchestration

- [x] 修复归档用例的 fileId 并发幂等竞态，确保重复消息不会重复分配、保存或发布事件。
- [x] 将 sameBlocks 改为按 blockId 建索引比较，并覆盖块顺序不同、缺块、多块和内容冲突场景。
- [x] 由实际 BlockLocation 涉及的逻辑盘集合推导 File.crossDisc，并以同一事实源决定跨盘索引写入。
- [x] 保持策略级锁、OPEN 逻辑盘行锁、单事务保存和提交后事件发布，补充失败回滚路径检查。
- [x] 检查新盘创建上下文，确保求解未选中的虚拟新盘不会被创建或持久化。

## Verification

- [x] 增加或更新领域验证：成功单盘、跨盘最少数量、64KB 对齐、单块超容量和搜索预算耗尽。
- [x] 强制单个 FileBlock 不超过 8MB，并校验装箱计划覆盖每个块且不重复。
- [x] 调整装箱目标为优先填充已有 OPEN 盘，避免仅因新盘可容纳整文件而留下不可利用的盘内碎片。
- [x] 增加或更新应用验证：并发重复 fileId、顺序无关块比较、不同内容冲突和提交后事件。
- [x] 增加事务回滚验证，确认 LogicalDisc、File、FileBlock 和跨盘关系不会留下部分结果。
- [x] 执行 `./mvnw.cmd -pl device-job-app -am -DskipTests clean compile` 并执行 OpenSpec 严格校验。
