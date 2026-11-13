# Design

## Context

参见 `proposal.md`。当前实现的关键约束：

- 文件来自上层 S3 / JuiceFS 桶，桶名是文件消息的天然入口。
- 现有策略设计把设备、型号和业务模式快照进逻辑盘，文件消息携带 `strategyId`。
- `LogicalDiscBurnCoordinator` 直接读取逻辑盘快照执行选盘，策略与逻辑盘存在两份事实。
- `CLEAN` 是设备任务，自动清理已改为 `FileCleanupPort` 异步请求。
- `MigrateProcessDefinition` 支持 `RETURN_DISC` / `KEEP_DISC` 分支。
- `TaskCreationStrategy` 是按 `TaskType` 构造任务的工厂策略，本设计的 `OperationStrategy` 是业务配置，两者不复用命名。

## Goals / Non-Goals

**Goals:**

- 建立 `Bucket → OperationStrategy → LogicalDisc` 单向层级。
- 逻辑盘只保存 `strategyId` 和自身容量/状态，不再复制策略配置。
- 策略在产生第一个逻辑盘后永久冻结，保证执行结果稳定。
- 文件消息以 `bucketName` 路由，支持多个桶、多套策略并存。

**Non-Goals:**

- 不实现策略配置前端页面。
- 不引入 Quartz 或运行期动态注册 cron 定时器。
- 不修改历史逻辑盘已固化的 `capacityBytes`。
- 不实现桶内容同步；桶只是策略上下文。

## Decisions

### 1. 层级与引用方向

```text
Bucket            bucketId, bucketName
    ▲ bucketId
OperationStrategy     strategyId, bucketId, deviceId, discModel, magazineIds, policies
    ▲ strategyId
LogicalDisc          logicalDiscId, strategyId, capacityBytes, usedBytes, status
```

每一层只引用上一层：

- `OperationStrategy` 保存 `bucketId`，唯一索引保证 1:1。
- `Bucket` 不保存 `strategyId`，避免双向引用。
- `LogicalDisc` 只保存 `strategyId`。

查询方向：

```text
bucketName → Bucket → strategyRepository.findByBucketId(bucketId) → OperationStrategy
LogicalDisc.strategyId → OperationStrategy
```

### 2. `Bucket` 是轻聚合

```text
Bucket
  bucketId
  bucketName
```

规则：

- `bucketName` 全局唯一，创建后不可修改。
- 桶永久不允许删除。
- 允许桶暂时没有策略；此时文件入盘被拒绝。
- 桶只提供创建、列表、详情接口。

替代方案：桶与策略合并成一个聚合。否决原因是 `OperationStrategy` 已有独立生命周期和大量配置，合并会让桶承担无关职责。

### 3. 策略归属文件桶，并保持独立聚合根

`OperationStrategy` 增加 `bucketId`，创建时必须绑定一个已存在的桶。

```text
OperationStrategy
  strategyId
  bucketId            // 1:1，唯一索引
  deviceId
  discModel
  magazineIds: Set<MagazineId>
  burnPolicy          // BurnPolicy(mode, cron)
  cleanPolicy         // CleanPolicy(mode, cron)
  migrateReturnMode
```

约束：

- 创建时必须至少绑定一个盘匣。
- 一个盘匣可以被多个策略绑定，不做排他占用。
- 绑定时策略和盘匣必须属于同一设备。
- `bucketId` 创建后不可修改；换桶等于新建策略。
- 没有启用/停用状态。

### 4. 策略配置在产生第一个逻辑盘后冻结

规则：

```text
策略还没有任何 LogicalDisc
  → deviceId / discModel / magazineIds / burnPolicy / cleanPolicy / migrateReturnMode 可任意修改

策略已产生 LogicalDisc
  → 全部配置永久冻结
  → 更新请求被拒绝
```

判断方式：

```text
logicalDiscRepository.existsByStrategyId(strategyId)
```

并发控制：

- 更新策略时使用 `strategyRepository.findByIdForUpdate(strategyId)` 锁住策略行，再检查逻辑盘存在性。
- 入盘创建逻辑盘前也先锁定同一策略行。
- 两个操作因此串行化，避免“检查时没有逻辑盘、保存后却已产生逻辑盘”的竞态。

不引入 `locked` 字段，避免额外状态与逻辑盘事实不一致。

### 5. 逻辑盘只引用策略，不保存快照

```text
LogicalDisc
  logicalDiscId
  spec                // LogicalDiscSpec(strategyId, capacityBytes)
  usedBytes
  fileCount
  status
  discId
```

删除字段：

```text
deviceId
discModel
burnMode
cleanMode
migrateReturnMode
```

逻辑盘容量在创建时由策略型号推导并固化：

```text
capacityBytes = strategy.discModel.usableCapacity
```

容量是逻辑盘自身事实，封盘后不再变化，因此保留在聚合中。

逻辑盘状态只有三种：

```text
OPEN       接收中，可写
SEALED     已封盘，数据冻结，等待刻录；刻录期间保持该状态
COMPLETED  刻录成功，生命周期结束，允许清理
```

刻录任务进度不进入逻辑盘状态。BURN 任务失败时逻辑盘保持 `SEALED`，调度器可以选择另一张物理光盘重试；
任务成功时由应用层调用 `markCompleted()` 并发布 `LogicalDiscCompletedEvent`。

### 6. 文件入盘按桶名路由

`FileDto` 携带 `bucketName`：

```text
bucketName
fileId
fileSize
filePath
chunks
```

入盘流程：

```text
bucketName
  → Bucket.findByName
  → strategyRepository.findByBucketId(bucketId)
  → strategyRepository.findByIdForUpdate(strategyId)   // 锁定，串行化冻结校验
  → LogicalDiscAllocationContext.current()/createNext()
  → LogicalDiscAllocationService 决定使用/封盘/创建下一张逻辑盘
  → 完整文件放不进单盘时按 Best-Fit Decreasing 跨盘分配，逻辑盘数量不设固定上限，单个块不拆分
```

应用层实现分配上下文并负责创建聚合、保存和事务；领域服务只决定分配规则，不访问 Repository。

`fileId` 全局唯一，幂等键仍直接使用 `fileId`。`File` 不保存单一逻辑盘 ID，
文件与逻辑盘通过 `FileBlock.logicalDiscId` 建立多对多映射；`FileBlock` 的 `logicalDiscId` 和地址在分配时写入。
`logical_disc_file.cross_disc` 是文件主状态；`file_cross_disc` 是只记录跨盘文件的冗余索引表，
每涉及一张逻辑盘一行，用于快速定位涉及的盘。块映射仍表达实际存储位置，回迁流程据此区分单盘与跨盘文件。
`FileBlock` 的原始大小使用 `BlockSize` 值对象，64KB 对齐占用由值对象推导；所属逻辑盘和起始地址组合为
`BlockLocation` 值对象。分配服务只负责顺序追加和容量截断。

失败场景：

- 桶名缺失：拒绝。
- 桶不存在：拒绝。
- 桶尚未绑定策略：拒绝，等待配置。

### 7. 刻录与清理通过 `strategyId` 读取策略

`LogicalDiscBurnCoordinator`：

- 由 `LogicalDisc.strategyId` 加载策略。
- `BurnPolicy.mode` 决定 `MANUAL / ON_FULL / SCHEDULED`。
- 选盘使用 `strategy.deviceId`、`strategy.magazineIds`、`strategy.discModel`。
- 逻辑盘在刻录期间保持 `SEALED`；成功时 `markCompleted()`，失败时保持 `SEALED` 等待换盘重试。
- 幂等键为 `strategy-burn:<logicalDiscId>:<discId>`，同一逻辑盘换盘重试不会复用失败任务。

`StrategyCleanupCoordinator`：

- 由 `LogicalDisc.strategyId` 加载策略。
- `CleanPolicy.mode` 决定 `AFTER_BURN` 或 `SCHEDULED`。
- 清理请求幂等键保持 `strategy-clean:<logicalDiscId>:<batchKey>`。

历史逻辑盘没有 `strategyId` 时，BURN 按旧的满盘自动刻录路径处理；清理不自动触发。

### 8. cron 用 `nextRunAt` + 巡检

`StrategyScheduleSweeper` 每 30 秒扫描到期策略：

- 使用 Spring `CronExpression` 计算下一次时间。
- 触发后先更新 `nextRunAt`，再处理该策略下所有 `SEALED` 逻辑盘。
- `processSealed` 通过“逻辑盘 + 物理盘”幂等键判断已有任务，重复巡检不会重复创建。
- 重启后按当前时间补偿一次。

### 9. BURN 编排保持统一任务入口

策略只决定“是否创建 BURN”，实际创建仍走 `CreateTaskUseCase`，执行仍走 `TaskScheduler`。

### 10. CLEAN 与 MIGRATE 保持既有语义

- 自动清理继续通过 `FileCleanupPort` 异步请求，不占用设备串行队列。
- MIGRATE 继续支持 `RETURN_DISC` / `KEEP_DISC`；回迁模式由创建请求提供，策略冻结保证同一逻辑盘后续读取稳定。

## Risks / Trade-offs

- [策略产生逻辑盘后完全冻结] → 换配置必须新建桶 + 策略；操作人员需要理解这是不可逆操作。
- [逻辑盘不再保存策略快照] → 执行时多一次策略查询；当前规模可接受，且策略已冻结，结果稳定。
- [桶不可删除、桶名不可修改] → 命名错误只能新建桶修正；接口层需要给出明确错误。
- [一个盘匣被多个策略绑定] → 可用光盘可能被多个策略竞争；由统一任务调度和设备串行执行保证不并发操作。
- [文件消息契约变更] → 上层必须从 `strategyId` 切换到 `bucketName`，旧消息会因桶名缺失被拒绝。
- [历史逻辑盘没有策略] → 保留旧满盘刻录路径；不做自动回填。

## Migration Plan

1. `V57` 新增 `file_bucket` 表，并给 `operation_strategy.bucket_id` 增加唯一索引（历史行允许 `NULL`）。
2. `V57` 删除 `logical_disc` 上的策略快照列，只保留 `strategy_id`。
3. 部署顺序：
   - 先上线桶表和桶接口。
   - 再上线策略 `bucketId` 绑定与冻结校验。
   - 最后切换 MQ 文件消息为 `bucketName`。
4. 回滚：
   - 恢复旧版文件消息字段和逻辑盘快照列需要回滚迁移；`V57` 的删列不可逆，生产回滚前必须先备份。
5. 数据修复：
   - 历史策略需要人工创建桶并补 `bucket_id`；历史逻辑盘 `strategy_id` 保留，快照信息已移除。

## Open Questions

- 上层文件系统清理完成后的回调协议（MQ、HTTP 或轮询）尚未确定；不改变本设计的端口边界。
- 桶补盘后的策略重试是否需要通知操作人员；可在告警能力中后续补充。
