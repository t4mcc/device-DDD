# Tasks

> 按 `AGENTS.md`：当前阶段不新增、不运行测试。以下验证以编译、迁移 SQL 检查、手动接口/日志检查和现有硬件桩流程为主。

## 1. 领域模型与策略快照

- [x] 1.1 新增 `OperationStrategy` 聚合及 `BurnMode`、`CleanMode`、`MigrateReturnMode`，校验设备/型号必填、`SCHEDULED` 必填 cron；聚合持有 `Set<MagazineId>` 并提供绑定/解绑行为，编译通过
- [x] 1.2 为 `LogicalDisc` 增加策略快照字段（`strategyId`、`deviceId`、`discModel`、`burnMode`、`cleanMode`、`migrateReturnMode`），容量改为按型号 `usableCapacity` 计算；`device-job-domain` 编译通过
- [x] 1.3 将 `LogicalDiscRepository.findOpenForUpdate()` 改为按 `strategyId` 查找 OPEN 逻辑盘，并保留 `strategyId` 为空的历史逻辑盘处理路径；编译通过
- [x] 1.4 为 `MigrateSpec` 增加 `returnMode`，默认 `RETURN_DISC`，并在任务创建与转换器中透传；编译通过

## 2. 策略持久化与配置接口

- [x] 2.1 新增 Flyway 迁移：`operation_strategy` 表、`strategy_magazine_binding` 表、`logical_disc` 策略快照列和 `(strategy_id, status)` 索引；检查迁移 SQL 可在 MySQL 8 执行
- [x] 2.2 新增 `OperationStrategyPO`、Mapper、Converter、Repository，并在仓储中加载/保存策略的盘匣 ID 集合；`device-job-type` 与 infrastructure 编译通过
- [x] 2.3 新增策略创建、修改、详情/列表 UseCase，创建时必须至少绑定一个盘匣，并调用领域服务校验同设备；同时提供绑定/解绑/查询盘匣 UseCase；编译通过
- [x] 2.4 新增 `StrategyController` 配置端点和策略-盘匣绑定端点，错误信息覆盖缺少设备/型号、非法 cron、跨设备绑定；手动调用端点验证返回结构
- [x] 2.5 更新 `AGENTS.md` 中的策略绑定、快照、cron 和迁移 head 说明；文档内容与实现一致

## 3. 文件路由与逻辑盘

- [x] 3.1 为 `LogicalDiscFileMessage` 增加 `strategyId`，入盘用例按策略路由；缺失 `strategyId` 时仅在单策略下回退，否则拒绝；手动构造 MQ 消息验证
- [x] 3.2 创建逻辑盘时复制策略快照并按型号计算目标容量；观察入盘日志中的 `strategyId`、型号和容量
- [x] 3.3 历史 `strategy_id` 为空的逻辑盘继续走旧容量与旧协调逻辑，避免升级后中断；编译并手动检查历史数据路径

## 4. 刻录编排

- [x] 4.1 新增策略范围选盘查询：设备、绑定盘匣列表、型号、`AVAILABLE`、剩余可写容量；用查询结果验证不会跨盘匣/跨型号选盘
- [x] 4.2 改造 `LogicalDiscBurnCoordinator`：`MANUAL` 不自动创建、`ON_FULL` 封盘后创建、稳定幂等键 `strategy-burn:<logicalDiscId>`、无资源保持 `FULL`；编译并检查重复事件不产生重复任务
- [x] 4.3 新增 `StrategyScheduleSweeper`，用 `CronExpression` 维护 `burnNextRunAt`，处理 `SCHEDULED` 刻录并跳过上一轮未结束的触发；巡检日志验证
- [x] 4.4 确认自动 BURN 仍通过 `CreateTaskUseCase` 创建并由 `TaskScheduler` 串行执行，不直接调用硬件；代码审查与运行日志验证

## 5. 清理编排

- [x] 5.1 新增 `FileCleanupPort` 及异步适配器边界，定义幂等请求键 `strategy-clean:<logicalDiscId>:<batchKey>`；编译通过
- [x] 5.2 修改 `FileArchiveStatePolicy`：文件归档状态保存后发布 `LogicalDiscArchivedEvent`；编译并检查事件发布时机
- [x] 5.3 新增清理协调器：`MANUAL` 不自动触发、`AFTER_BURN` 监听归档事件、`SCHEDULED` 由 sweeper 触发；重复事件不重复提交
- [x] 5.4 定义清理成功/失败回调边界：成功后才允许 `File.markOnlineRemoved()`，失败保持可重试；手动 `CLEAN` 入口保持可用
- [x] 5.5 验证自动清理不再创建占用设备队列的 `CLEAN` 任务，清理请求不阻塞 BURN/MIGRATE；检查任务表与日志

## 6. 回迁编排

- [x] 6.1 修改 `MigrateProcessDefinition`：`RETURN_DISC` 保持现有归还链路，`KEEP_DISC` 在 `EXECUTED` 后直接完成；编译通过
- [x] 6.2 `KEEP_DISC` 后续回迁检测到目标光驱已有同一光盘时跳过 `RESERVE_DRIVE` 和装载动作；用硬件桩手动跑两次回迁验证
- [x] 6.3 保留人工还盘：通过现有 `/api/tasks/drive/return` 的 MOVE 任务归还原盘匣；手动调用验证
- [x] 6.4 确认不还盘后光驱查询仍显示当前光盘和占用状态，避免被误判为空闲；查询接口验证

## 7. 集成与回归

- [x] 7.1 将策略快照接入自动 BURN、CLEAN、MIGRATE 的创建参数和幂等键；检查任务表字段与请求 ID
- [x] 7.2 增加策略驱动开关或等价回滚路径，可临时恢复旧满盘刻录和默认还盘行为；配置检查
- [ ] 7.3 执行 `.\mvnw.cmd -pl device-job-app -am -DskipTests compile`，并手动走一遍“策略配置 → 入盘 → 满盘刻录 → 清理请求 → 回迁”冒烟流程

## Workflow follow-up

- 在评审通过后归档本 change。
- 归档后确认策略配置接口、迁移和 `AGENTS.md` 已同步到主规格。
