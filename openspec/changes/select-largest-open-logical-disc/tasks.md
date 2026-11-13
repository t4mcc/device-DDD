# Tasks

## 1. 仓储候选盘查询与并发边界

- [x] 1.1 扩展 `LogicalDiscRepository`，提供按 `StrategyId` 查询全部 OPEN 逻辑盘并在当前事务中按剩余容量降序、逻辑盘 ID 升序锁定；通过源码检查确认查询只限定目标策略和 OPEN 状态
- [x] 1.2 在 `LogicalDiscRepositoryImpl` 实现候选查询，并处理“没有候选行时的策略级并发互斥”；用 `-DskipTests clean compile` 验证 MyBatis-Plus 映射和模块编译
- [x] 1.3 保持策略行锁与候选盘行锁的获取顺序一致，避免策略更新、文件入盘和并发创建逻辑盘形成锁顺序反转；通过代码审查确认所有入盘路径遵循同一顺序

## 2. 领域分配规则

- [x] 2.1 调整 `LogicalDiscAllocationService` 的输入和结果模型，使领域服务接收已锁定的候选逻辑盘及创建下一张盘的上下文，不访问 Repository；用源码检查确认单盘/跨盘判定基于 `BlockSize.allocatedBytes()` 总和
- [x] 2.2 实现候选盘按剩余容量优先的整文件判断：能放入最大候选盘时只分配该盘，不能放入时按候选盘顺序分配完整块；验证边界包括刚好放满、原始大小能放下但对齐大小放不下、候选盘为空
- [x] 2.3 实现按块大小 Best-Fit Decreasing 的跨盘分配、候选盘复用、新盘创建和单块超容量拒绝；验证未承载文件块的候选盘不计入 `usedDiscs` 或跨盘状态，且文件可使用任意数量逻辑盘
- [x] 2.4 确保失败时由事务回滚所有已修改的逻辑盘、文件块、文件和跨盘关系；通过检查领域服务无持久化调用且异常路径不吞异常来验证

## 3. 应用层入盘编排

- [x] 3.1 修改 `IngestLogicalDiscFileUseCaseImpl`，在桶名解析并锁定策略后加载全部候选 OPEN 盘，将查询结果交给领域服务，并由应用层实现创建新盘、保存聚合和事务边界；用 `-DskipTests clean compile` 验证
- [x] 3.2 删除只加载一张 OPEN 盘和按旧前缀循环创建的路径，保持 `fileId` 幂等、MQ 参数校验及策略冻结竞态保护；通过源码检查确认重复消息不重新占用容量
- [x] 3.3 根据实际 `BlockLocation` 去重结果设置 `File.crossDisc`，保存单盘/跨盘关系并只在事务提交后发布封盘事件；用持久化代码检查确认普通文件不写 `file_cross_disc`

## 4. 文档与集成验证

- [x] 4.1 更新根 `AGENTS.md`、相关 OpenSpec 设计或领域注释，明确候选盘按剩余容量选择、整文件对齐容量判断和应用层/领域服务职责；通过文本搜索确认没有保留“只查一张 OPEN 盘”的误导描述
- [x] 4.2 运行 `openspec.cmd validate select-largest-open-logical-disc --strict`，确认 proposal、spec、design、tasks 全部通过
- [x] 4.3 按项目默认规则运行 ` .\mvnw.cmd -pl device-job-app -am -DskipTests clean compile`，确认所有受影响模块编译通过；不运行或修改测试，除非用户明确要求

## Workflow follow-up

- 在实现和审查完成后运行 `/opsx-archive` 归档变更，并验证归档后的主规范内容。
