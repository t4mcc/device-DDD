# Tasks

> 按 `AGENTS.md`：当前阶段不新增、不运行测试。以下验证以编译、迁移 SQL 检查、手动接口/日志检查和现有硬件桩流程为主。

## 1. 文件桶

- [x] 1.1 新增 `BucketId`、`Bucket` 聚合，校验 `bucketId` / `bucketName` 必填
- [x] 1.2 新增 `BucketRepository` 端口（按 ID、按桶名、存在性、列表、保存）
- [x] 1.3 新增 `BucketPO`、Mapper、Converter、Repository 实现；`bucketName` 唯一索引
- [x] 1.4 新增 `BucketUseCase`：创建时校验桶名唯一，提供详情和列表；不提供改名、删除入口
- [x] 1.5 新增 `BucketController`：`GET /api/buckets`、`GET /api/buckets/{id}`、`POST /api/buckets`
- [x] 1.6 新增 Flyway `V57__file_bucket.sql`：创建 `file_bucket` 表和桶名唯一索引

## 2. 策略归属文件桶

- [x] 2.1 `OperationStrategy` 增加 `bucketId`，创建时必须归属文件桶；`bucketId` 创建后不可修改
- [x] 2.2 `CreateOperationStrategyCommand`、`CreateOperationStrategyRequest`、`OperationStrategyVO` 增加 `bucketId`
- [x] 2.3 创建策略时校验桶存在，并拒绝“一个桶绑定多个策略”
- [x] 2.4 `V57` 给 `operation_strategy.bucket_id` 增加唯一索引（历史行允许 `NULL`）
- [x] 2.5 策略 PO / Converter / Repository 支持 `bucketId` 读写，并提供 `findByBucketId` / `existsByBucketId`

## 3. 策略冻结

- [x] 3.1 更新策略前通过 `logicalDiscRepository.existsByStrategyId` 判断是否已产生逻辑盘
- [x] 3.2 已产生逻辑盘时拒绝修改策略配置，并返回明确错误
- [x] 3.3 更新策略和入盘创建逻辑盘都锁定同一策略行，消除冻结校验竞态
- [x] 3.4 策略更新不接收 `bucketId`，桶归属保持不可变

## 4. 逻辑盘解耦

- [x] 4.1 `LogicalDisc` 删除 `deviceId`、`discModel`、`burnMode`、`cleanMode`、`migrateReturnMode` 快照字段
- [x] 4.2 `LogicalDisc` 只保留 `strategyId`；创建时仍由策略型号推导并固化 `capacityBytes`
- [x] 4.3 更新 `LogicalDiscPO`、`LogicalDiscConverter`、`LogicalDiscVO`，移除对应持久化列和查询字段
- [x] 4.4 `V57` 删除 `logical_disc` 上的策略快照列，保留 `strategy_id` 与 `(strategy_id, status)` 索引
- [x] 4.5 删除不再使用的全局容量回退路径 `LogicalDiscCapacityPolicy` 和相关配置

## 5. 文件入盘

- [x] 5.1 `LogicalDiscFileMessage` 由 `strategyId` 改为 `bucketName`
- [x] 5.2 入盘按 `bucketName → Bucket → OperationStrategy` 解析策略，并锁定策略行
- [x] 5.3 桶名缺失、桶不存在、桶未配置策略时拒绝消息
- [x] 5.4 逻辑盘查找改为按 `strategyId` 获取 OPEN 逻辑盘；`fileId` 继续全局幂等
- [x] 5.5 删除 `device-job.strategy.enabled` 回退开关，策略改为必选路径

## 6. 刻录与清理

- [x] 6.1 `LogicalDiscBurnCoordinator` 通过 `LogicalDisc.strategyId` 加载策略，读取刻录模式和选盘范围
- [x] 6.2 选盘使用策略当前 `deviceId`、`magazineIds`、`discModel`；无策略的历史逻辑盘保留旧的满盘路径
- [x] 6.3 `StrategyCleanupCoordinator` 通过 `strategyId` 读取 `CleanPolicy`，支持 `AFTER_BURN` 和 `SCHEDULED`
- [x] 6.4 `StrategyScheduleSweeper` 继续按 cron 巡检，`nextRunAt` 仅作为持久化调度状态
- [x] 6.5 BURN 仍通过 `CreateTaskUseCase` 创建并由 `TaskScheduler` 串行执行，幂等键为 `strategy-burn:<logicalDiscId>:<discId>`

## 7. 文档

- [x] 7.1 更新 `AGENTS.md`：桶 → 策略 → 逻辑盘层级、冻结规则、`bucketName` 入盘、迁移 head `V57`
- [x] 7.2 更新 OpenSpec `proposal` / `design` / `specs` / `tasks` 为桶驱动模型
- [x] 7.3 增加 `file-bucket` capability 规格

## 8. 验证

- [x] 8.1 执行 `.\mvnw.cmd -pl device-job-app -am -DskipTests clean compile` 通过
- [x] 8.2 执行 `openspec validate add-operation-strategy --strict` 通过
- [ ] 8.3 手动冒烟：创建桶 → 配置策略 → 入盘 → 满盘刻录 → 清理请求 → 回迁（MySQL 未启动，待环境恢复）

## Workflow follow-up

- 在评审通过后归档本 change。
- 归档后确认桶/策略接口、`V57` 迁移和 `AGENTS.md` 已同步到主规格。
