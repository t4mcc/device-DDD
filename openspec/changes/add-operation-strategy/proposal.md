# Proposal

## Why

上层系统按 S3 / JuiceFS 桶组织待归档文件，每个桶绑定一套生产策略。策略决定使用哪台设备、哪种光盘型号、哪些盘匣，以及刻录、清理和回迁行为；逻辑盘只是策略下按容量攒出来的一批文件。

现有设计把策略配置快照进逻辑盘，并让 MQ 文件消息携带 `strategyId`，无法表达“桶决定策略”的真实关系，也导致策略修改与在途逻辑盘之间出现双份事实。

## What Changes

- 新增 `Bucket` 聚合，只有 `bucketId`、`bucketName`；桶名全局唯一、创建后不可修改，桶永久不允许删除。
- `OperationStrategy` 增加 `bucketId`，与文件桶 1:1；一个桶最多绑定一个策略，一个策略只属于一个桶。
- 层级固定为 `Bucket → OperationStrategy → LogicalDisc`，每一层只引用上一层。
- 策略在产生第一个逻辑盘之前可以任意修改；一旦 `LogicalDisc` 引用了该策略，全部配置永久冻结，要换配置只能新建桶 + 策略。
- `LogicalDisc` 只保存 `strategyId`，移除 `deviceId`、`discModel`、`burnMode`、`cleanMode`、`migrateReturnMode` 等策略快照。
- 逻辑盘目标容量仍在创建时推导并固化：`capacityBytes = strategy.discModel.usableCapacity`。
- MQ 文件消息由 `strategyId` 改为 `bucketName`：`bucketName → Bucket → OperationStrategy → LogicalDisc`。
- BURN、CLEAN、MIGRATE 执行时通过逻辑盘 `strategyId` 读取策略当前配置；策略已冻结，因此结果稳定。
- 满盘刻录和定时刻录仍从策略设备、绑定盘匣和固定型号中选择物理光盘。
- 自动清理、MIGRATE 不还盘、cron 巡检等既有策略行为保持不变。

## Capabilities

### New Capabilities

- `file-bucket`: 文件桶聚合、唯一桶名、不可修改与不可删除规则，以及桶的创建/查询接口。
- `operation-strategy`: 策略归属文件桶、固定型号、多盘匣绑定、业务模式、策略冻结，以及逻辑盘只引用 `strategyId`。
- `strategy-burn-orchestration`: 手动/满盘/定时刻录模式，以及按策略设备、绑定盘匣列表、型号选择物理光盘。
- `strategy-cleanup-orchestration`: 手动/刻录后/定时清理模式，以及异步文件系统清理请求和文件归档状态衔接。
- `strategy-migration-orchestration`: 回迁还盘与不还盘两种执行语义，包括光驱占用、批次复用和人工还盘。

### Modified Capabilities

<!-- openspec/specs/ 当前为空；本次新增能力，无既有主规格需要修改。 -->

## Impact

- `device-job-domain`：新增 `Bucket` 聚合与 `BucketId`；`OperationStrategy` 增加 `bucketId`；`LogicalDisc` 删除策略快照字段。
- `device-job-case`：新增桶 UseCase；策略创建校验桶绑定、更新校验冻结；入盘按桶名路由；BURN/CLEAN 通过 `strategyId` 读取策略。
- `device-job-infrastructure`：新增桶 PO/Mapper/Converter/Repository；策略 PO/Converter 增加 `bucketId`；逻辑盘持久化删除快照列。
- `device-job-trigger`：新增 `/api/buckets`；策略创建请求增加 `bucketId`。
- `device-job-type`：MQ 文件消息改为 `bucketName`；桶 DTO/VO；逻辑盘 VO 删除策略快照字段。
- `device-job-app`：新增 Flyway `V57` 迁移。
- 兼容性：逻辑盘不再保存策略快照，历史逻辑盘只保留 `strategy_id`；文件入盘契约由 `strategyId` 改为 `bucketName`。**BREAKING**
