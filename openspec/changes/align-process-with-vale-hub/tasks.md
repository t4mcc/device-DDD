## 1. Domain 流程聚合

- [x] 1.1 新增 `Burn`、`Scan`、`Move`、`Fetch`、`Flip` 流程聚合与状态枚举
- [x] 1.2 为每个聚合补齐 `processId`、`taskId`、业务字段和状态迁移方法
- [x] 1.3 新增统一 `ProcessRepository` 端口：按类型 + processId 读取、按 taskId 查询、保存
- [x] 1.4 保留 `Task`/`TaskSpec` 不变，流程聚合只引用 taskId 和资源 ID

## 2. 统一流程表持久化

- [x] 2.1 新增 Flyway 迁移：`process_record` 单流程表（含 process_type 与业务字段）
- [x] 2.2 新增 `ProcessRecordPO`、Mapper、Converter
- [x] 2.3 实现 `ProcessRepository`，按 processType 映射到 Burn/Scan/Move/Fetch/Flip
- [x] 2.4 不迁移旧 `process_instance` 数据（用户确认历史数据可丢弃）
- [x] 2.5 提供统一只读流程查询

## 3. 应用层 process 重构

- [x] 3.1 新增 `cases/process/burn`：BurnStartProcess、BurnMoveProcess、BurnProcess、BurnReturnProcess、BurnTaskFinalizer
- [x] 3.2 新增 `cases/process/scan`：ScanStartProcess、ScanMoveProcess、ScanProcess、ScanReturnProcess、FlipProcess
- [x] 3.3 新增 `cases/process/manager`：Burn/Scan/Move/Fetch ProcessManager
- [x] 3.4 新增 `cases/process/executor`：MoveProcessExecutor、MovePositionService、DevicePositionResolver、ScanResultTransactionService、ScanTaskFinalizer
- [x] 3.5 新增 `cases/process/handler`：DeviceResultHandler、DeviceResultHandlerFactory
- [x] 3.6 manager 内部按 processId/taskId/status 做重复回执幂等

## 4. 设备回执与调度接入

- [x] 4.1 设备回执入口改为通过 `DeviceResultHandlerFactory` 路由
- [x] 4.2 移除旧 `ProcessManager`/`ProcessAction`/`ProcessDefinition` 回执路径
- [x] 4.3 新增 `TaskExecutionStrategyFactory` 与 Burn/Scan/Move/Fetch/Clean 策略
- [x] 4.4 新增 `TaskResourceSelector` 与光盘/光驱、扫描、无资源策略
- [x] 4.5 `TaskScheduler` 改为取任务 → 分配资源 → 选策略 → 启动流程

## 5. 清理与验证

- [x] 5.1 删除/归档旧的 `burn/scan/migrate/move` 流程定义包
- [x] 5.2 确认 BURN/SCAN/MIGRATE/MOVE 全部走新流程聚合
- [x] 5.3 执行 `.\mvnw.cmd -pl device-job-app -am -DskipTests compile`
- [x] 5.4 执行 `openspec validate align-process-with-vale-hub`
- [x] 5.5 当前阶段不新增、不修改、不运行测试；后续授权后补流程聚合与回执路由测试
