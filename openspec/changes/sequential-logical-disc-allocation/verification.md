# Verification

## 执行结果

- Java 17.0.12：`./mvnw.cmd -pl device-job-app -am -DskipTests clean compile` 通过，7 个 reactor 模块全部 SUCCESS。
- `openspec.cmd validate sequential-logical-disc-allocation --strict` 通过。
- `git diff --check` 通过；仅提示仓库既有 LF/CRLF 转换。
- 未修改、编译或运行测试，未启动数据库、后端或真实硬件。

## 代码路径审查

以下为静态推演，非自动化测试结果。单块现有业务上限为 8 MiB，保留不变；规范中的 GiB 示例按 MiB 等比例推演。

| 场景 | 核对结果 |
| --- | --- |
| 旧盘剩余 5 MiB，块为 6 MiB、1 MiB，下一盘至少 7 MiB | 旧盘不接收块，seal 后进入 changedDiscs；两块按顺序进入下一盘，crossDisc 为 false |
| 多张旧盘均放不下下一块 | blockIndex 不前进，依次 seal 并切盘；同一块只在成功分配后递增索引 |
| 多 OPEN 盘和跨文件续写 | 仓储 SQL 按 ID 升序且不再按剩余容量二次排序；领域按 ID 排序副本，先继续最小 ID 的 OPEN 盘 |
| 对齐与精确写满 | 使用 allocatedBytes 判断剩余空间和累加 offset；addFile 在占用等于容量时自动 seal，不为文件结尾创建空盘 |
| 最后一盘未满 | 结束本文件分配后保留 OPEN；每文件每盘只结算一次 addFile，fileCount 不按块增加 |
| 后续块超过新盘容量 | validate 在读取候选盘、创建新盘或分配地址前遍历全部块，抛 AllocationCapacityException |
| 仅封盘持久化与失败回滚 | 入盘事务保存 changedDiscs 和文件/块；保存失败时不执行 afterCommit，封盘事件不发布 |
| 跨盘索引与归档 | crossDisc 从块位置计算；FileRepositoryImpl 只为实际承载盘写跨盘索引；FileArchiveStatePolicy 仍检查全部块所在盘已完成 |
| 自动、手动、定时刻录 | 封盘事件在文件入盘事务提交后发布；自动模式处理 SEALED 且不要求 usedBytes 等于容量，手动/定时保留原门控 |
| 资源重试与串行执行 | 保留 SEALED 巡检、稳定刻录 requestId 和原 TaskScheduler；分配过程不调用硬件 |
| 重复文件 | 保留策略锁后原幂等检查，相同内容直接返回，不重复执行分配或封盘 |

## 后续测试影响

下列测试仍引用已删除的类型，按本变更的测试授权约束保留原样。包含 test-compile 的构建（包括仅设置 `-DskipTests` 的 install）需要先同步这些测试：

- `device-job-domain/src/test/java/org/dxy/domain/service/LogicalDiscPackingSolverTest.java`
- `device-job-domain/src/test/java/org/dxy/domain/service/LogicalDiscPackingScorePolicyTest.java`
- `device-job-domain/src/test/java/org/dxy/domain/service/LogicalDiscAllocationThresholdEvaluationTest.java`
- `device-job-domain/src/test/java/org/dxy/domain/service/LogicalDiscAllocationStrategyTest.java`

既有分配行为断言也需要在用户明确要求测试工作后按新规范复核。此次完成状态表示所列生产改造、文档、编译和静态审查任务完成，不代表测试套件通过。
