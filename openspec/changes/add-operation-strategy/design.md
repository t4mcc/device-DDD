# Design

## Context

参见 `proposal.md`。现有实现的关键约束：

- 满盘自动刻录写死在 `LogicalDiscBurnCoordinator`，没有策略查询。
- 逻辑盘容量来自全局 `LogicalDiscCapacityPolicy`，不是按光盘型号。
- `LogicalDiscRepository.findOpenForUpdate()` 只支持一个全局 OPEN 逻辑盘。
- `CLEAN` 是设备任务，`TaskScheduler` 目前没有订阅 `CleanTaskCreatedEvent`；自动清理会额外依赖 30 秒巡检。
- `MigrateProcessDefinition` 固定执行“装载 → 回迁 → 归还”，没有“不还盘”分支。
- `FileArchiveStatePolicy` 在 BURN 成功后异步收敛文件归档状态；Guava EventBus 不保证监听器顺序。
- `TaskCreationStrategy` 是按 `TaskType` 构造任务的工厂策略，本设计的 `OperationStrategy` 是业务配置，两者不复用命名。

## Goals / Non-Goals

**Goals:**

- 用可持久化的 `OperationStrategy` 绑定设备、固定光盘型号，并持有盘匣 ID 集合。
- BURN、CLEAN、MIGRATE 的行为由策略快照决定。
- 逻辑盘容量、选盘范围、定时触发都与策略一致。
- 在途逻辑盘不受后续策略修改影响。
- 保留统一 `CreateTaskUseCase` / `TaskScheduler` 执行模型。

**Non-Goals:**

- 不实现策略配置前端页面。
- 不引入 Quartz 或运行期动态注册 cron 定时器。
- 不让策略直接执行硬件动作或绕过任务模型。
- 不在本次改造历史逻辑盘的容量和归属。

## Decisions

### 1. `OperationStrategy` 是独立聚合根

策略必须持久化并由设备定位，因此是聚合根，而不是 `Device` 内的值对象。策略创建后立即可用，没有启用/停用状态。

核心字段：

```text
OperationStrategy
  strategyId
  deviceId
  discModel           // 固定型号
  burnMode            // MANUAL / ON_FULL / SCHEDULED
  burnCron
  cleanMode           // MANUAL / AFTER_BURN / SCHEDULED
  cleanCron
  // burnNextRunAt / cleanNextRunAt 是持久化调度状态，不属于聚合业务字段
  migrateReturnMode   // RETURN_DISC / KEEP_DISC
```

策略与盘匣是多对多关系，由聚合内的盘匣 ID 集合表达：

```text
OperationStrategy
  magazineIds: Set<MagazineId>
```

约束：

- 创建策略时必须至少绑定一个盘匣。
- 一个策略可以绑定多个盘匣。
- 一个盘匣可以被多个策略绑定，不做排他占用。
- 绑定时策略和盘匣必须属于同一设备。
- `discModel` 必须来自已有 `DiscModel` 目录。
- `SCHEDULED` 模式必须配置合法 cron。

替代方案：拆成 `BurnStrategy` / `CleanStrategy` / `MigrateStrategy` 三个聚合。否决原因是当前业务按一个策略组合配置，拆开会增加关联和一致性成本。

### 2. 逻辑盘快照策略，而不是引用可变策略

创建逻辑盘时复制以下字段到 `logical_disc`：

```text
strategy_id
device_id
disc_model
burn_mode
clean_mode
migrate_return_mode
capacity_bytes      // 已有字段，值改为按型号推导
```

替代方案：只存 `strategyId`，运行时实时查询策略。否决原因是策略修改会影响在途逻辑盘，不符合已确认的业务规则；引入策略版本表则超出当前复杂度。

逻辑盘容量计算：

```text
capacity_bytes = disc_model.usableCapacity
```

`LogicalDiscRepository.findOpenForUpdate(strategyId)` 改为按策略查找 OPEN 逻辑盘，避免不同策略共用同一个逻辑盘。

### 3. 文件入盘显式携带 `strategyId`

同一设备可能有多个盘匣策略，仅凭文件信息无法决定归属。`LogicalDiscFileMessage` 增加 `strategyId`。

兼容策略：

- 消息带 `strategyId`：直接路由到对应策略。
- 消息不带 `strategyId`：仅当系统内恰好存在一个策略时回退到该策略，否则拒绝并进入校验失败处理。

替代方案：每个策略一个 RabbitMQ 队列。该方案也可行，但会让策略创建/删除与 MQ 声明耦合，先不采用。

### 4. 选盘严格限制在策略范围

新增策略选盘查询：

```text
device_id = strategy.deviceId
home_magazine_id IN (strategy 绑定的盘匣列表)
model = strategy.discModel.model
status = IN_LIBRARY
availability = AVAILABLE
usable_capacity - used_capacity >= logicalDisc.usedBytes
```

`LogicalDiscBurnCoordinator` 改为使用逻辑盘快照中的 `strategyId` 重新加载策略，再按 `strategy.getMagazineIds()` 查询绑定盘匣，不再调用全局 `discRepository.findAvailable()`。没有匹配光盘时保持 `FULL`，等待补盘。

### 5. cron 用 `nextRunAt` + 巡检

新增 `StrategyScheduleSweeper`：

- 每 30 秒扫描 `burnNextRunAt <= now` 或 `cleanNextRunAt <= now` 的策略。
- 使用 Spring `CronExpression` 计算下一次时间。
- 触发后先更新 `nextRunAt`，再创建任务，避免同一轮重复触发。
- 上一轮未结束时跳过本轮，不排队补跑。
- 重启后若 `nextRunAt` 为空或已过期，按当前时间重新计算一次并执行一次补偿。

替代方案：每个策略动态注册 `TaskScheduler`。否决原因是重启恢复、注销和并发控制复杂，且与现有巡检架构不一致。

### 6. BURN 编排保持统一任务入口

策略只决定“是否创建 BURN”，实际创建仍走 `CreateTaskUseCase`，执行仍走 `TaskScheduler`。

幂等键：

```text
strategy-burn:<logicalDiscId>
```

重复封盘事件、巡检和定时触发都复用该键。

### 7. CLEAN 从设备任务解耦为异步文件系统请求

自动清理不创建 `CLEAN` 设备任务，改为调用新的 `FileCleanupPort`：

```text
FileCleanupPort.request(strategyId, logicalDiscId, fileIds, requestId)
```

实现可以是 MQ、HTTP 或上层文件系统 SDK；本设计只定义端口和幂等键：

```text
strategy-clean:<logicalDiscId>:<batchKey>
```

触发顺序：

```text
BURN 成功
  → FileArchiveStatePolicy 标记 archived
  → 发布 LogicalDiscArchivedEvent
  → CleanPolicy 监听该事件（AFTER_BURN）或 cron 巡检（SCHEDULED）
  → FileCleanupPort 异步请求
```

不能让清理策略直接监听 `TaskCompletedEvent` 并假设文件已经 archived；必须依赖归档状态收敛后的明确事件。

清理成功后的 `File.online=false` 由上层回调或清理结果事件驱动；清理失败不得提前修改 `online`。现有手动 CLEAN 任务和入口保留。

### 8. MIGRATE 用流程分支支持“不还盘”

`MigrateSpec` 增加可选 `returnMode`，默认 `RETURN_DISC`。自动回迁任务从逻辑盘快照写入 `KEEP_DISC` 或 `RETURN_DISC`。

`MigrateProcessDefinition` 在 `EXECUTED` 后分支：

```text
RETURN_DISC:
  EXECUTED → EJECT_TRAY_RETURN → ... → COMPLETED

KEEP_DISC:
  EXECUTED → COMPLETED
```

`KEEP_DISC` 时：

- 光盘保留在光驱，`Drive.status=BUSY`，`currentDiscId` 保持。
- 下一次回迁任务检测到目标光驱已有同一光盘时，跳过 `RESERVE_DRIVE` 和装载动作，直接进入 `EXECUTE`。
- 人工还盘继续使用现有 `/api/tasks/drive/return` 的 MOVE 任务。

替代方案：新增 `TaskType.MIGRATE_KEEP`。否决原因是会扩散任务类型、请求 DTO、Controller 和调度注册；流程分支更集中。

### 9. 策略与盘匣绑定

- 盘匣 ID 集合属于 `OperationStrategy` 聚合。
- 查询策略配置时一并加载盘匣 ID 集合；当前规模（数百个 ID）不构成性能瓶颈。
- 绑定时由领域服务校验策略和盘匣属于同一设备。
- 一个盘匣允许被多个策略绑定，不做排他占用。
- 持久化可以使用关联表承载集合，但领域层不单独建立绑定聚合/实体。

## Risks / Trade-offs

- [一个盘匣被多个策略绑定] → 同一盘匣的可用光盘可能被多个策略竞争；由统一任务调度和设备串行执行保证不并发操作。
- [文件消息新增 `strategyId` 是契约变更] → 提供“单策略回退”，并让校验失败进入死信/告警。
- [自动清理不再走设备任务] → 需要新增上层文件系统集成和清理结果回调；手动 CLEAN 继续保留作为兜底。
- [不还盘导致光驱长期 BUSY] → 查询接口必须暴露占用状态；设备维护时提供人工还盘流程。
- [Guava EventBus 无顺序保证] → 清理必须依赖归档后的专用事件，不能依赖监听器注册顺序。
- [cron 巡检最多 30 秒延迟] → 对精度要求高的场景可缩短巡检间隔；不接受动态定时器。
- [历史逻辑盘没有策略快照] → 保留旧逻辑盘的全局容量/旧协调逻辑直到完成，新逻辑盘强制走策略。

## Migration Plan

1. 新增 Flyway 迁移：
   - `operation_strategy` 表。
   - `strategy_magazine_binding` 多对多绑定表。
   - `logical_disc` 增加策略快照字段和 `(strategy_id, status)` 索引。
   - 可选：为现有设备创建默认策略，或保持历史逻辑盘 `strategy_id = null`。
2. 部署顺序：
   - 先上线策略表、查询和配置接口。
   - 再上线文件消息 `strategyId` 兼容逻辑。
   - 最后切换 BURN/CLEAN/MIGRATE 策略协调器。
3. 回滚：
   - 关闭策略驱动开关，恢复 `LogicalDiscBurnCoordinator` 旧全局选盘和 `MIGRATE` 默认还盘。
   - `strategy_id` 为空的逻辑盘继续走旧逻辑。
4. 数据修复：
   - 若已有逻辑盘需要归属策略，按设备/盘匣/型号人工补快照。

## Open Questions

- 上层文件系统清理完成后的回调协议（MQ、HTTP 或轮询）尚未确定；不改变本设计的端口边界。
- 盘匣补盘后的策略重试是否需要通知操作人员；可在告警能力中后续补充。
