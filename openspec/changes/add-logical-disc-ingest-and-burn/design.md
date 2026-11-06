## Context

当前系统的业务单位是“一张物理光盘 + 一个 BURN 任务”。`BURN` 任务由 `CreateTaskUseCase` 创建，`TaskScheduler` 通过 `BurnTaskExecutor` 驱动现有 BURN Process Manager，流程只接收 `discId` / `driveId`，不知道本次要刻录哪些文件。

外部文件通过 MQ 持续到达，系统需要先按容量把文件攒成逻辑盘，再在满盘时自动选盘、选光驱并启动现有刻录流程。逻辑盘必须与物理光盘一对一，逻辑容量低于物理容量以预留坏块和刻录开销。本设计新增 `LogicalDisc` 聚合和 MQ 接入，但复用现有任务创建、调度、BURN PM 和终态策略，不新增任务类型或第二套硬件执行链路。

## Goals / Non-Goals

**Goals:**

- 以 `LogicalDisc` 聚合可靠地接收、校验、幂等保存文件及文件块元数据。
- 按可配置的逻辑容量聚合文件，容量不足时封盘并开启新逻辑盘。
- 满盘后自动选择可用物理光盘和空闲光驱，创建带 `logicalDiscId` 的 BURN 任务。
- 在资源不足、服务重启、重复消息等情况下保持幂等，不丢文件、不重复刻录。
- 在不破坏手工 BURN 的前提下，让 BURN 流程可取得逻辑盘文件清单。

**Non-Goals:**

- 不生成 ISO、不移动文件内容、不校验文件路径在存储上是否真实存在；只记录外部系统提供的清单。
- 不新增 `TaskType`、`TaskExecutor` 或新的调度入口；自动刻录仍使用 `BURN`。
- 不实现前端管理页面；只提供只读查询接口。
- 不在本次实现刻录失败后的自动重刻；失败逻辑盘进入人工处理状态。
- 不解决多实例同时消费同一队列的全局顺序问题；本期按单消费者设计并记录限制。

## Decisions

### 1. `LogicalDisc` 作为独立聚合，文件/文件块是其子对象

`LogicalDisc` 只持有 `logicalDiscId`、`capacityBytes`、`usedBytes`、`fileCount`、`status`、绑定的 `discId`、`burnTaskId` 和错误信息；光驱属于 BURN 任务，不进入逻辑盘状态。`LogicalDiscFile` 和 `LogicalDiscChunk` 通过独立仓储按需读写，不把单盘可能上百万的文件清单载入聚合。

- 文件记录包含 `logicalDiscId`、`fileId`、`fileSize`、`filePath`、顺序；`fileId`、`chunkId` 使用 `Long`。文件块包含 `chunkId`、`chunkSize`、`chunkPath`、顺序。
- 聚合只通过 `addFile`、`seal`、`markBurning`、`markBurned`、`markBurnFailed` 改变状态；容量判断和状态迁移在聚合内完成。
- `Disc` 不被逻辑盘对象引用，只保存 `discId`；一对一绑定由 `LogicalDisc.discId` 唯一约束保证。
- **理由**：文件清单是逻辑盘的业务内容，放在同一聚合内可以原子校验容量并避免应用层拼接状态。
- **备选**：`LogicalDisc` 只存汇总，文件独立聚合。放弃，原因是文件追加与容量更新需要跨聚合事务，容易产生半成品。

### 2. 逻辑容量由策略计算，默认物理容量的 80%

新增 `LogicalDiscCapacityPolicy`（应用层配置策略），从配置读取：

```yaml
device-job:
  logical-disc:
    physical-capacity-bytes: 107374182400  # 100 GiB
    usable-ratio: 0.8                      # 逻辑容量 80 GiB
```

容量计算使用 `floor(physicalCapacityBytes * usableRatio)`，存储为 `long` 字节。新增逻辑盘时固化容量，后续配置变更不影响已创建逻辑盘。所有文件大小、块大小和已用容量统一使用字节。

- 追加前用 `fileSize > capacityBytes - usedBytes` 判断，避免 `usedBytes + fileSize` 溢出。
- 文件可以恰好装满；装不下下一个文件时封存当前盘并创建新盘，而不是允许超过容量。
- **理由**：逻辑盘先于物理盘选择创建，不能依赖光盘实时容量；配置化可以按盘型调整预留比例。

### 3. MQ 默认使用 Spring AMQP / RabbitMQ，适配器隔离在 infrastructure

新增 `spring-boot-starter-amqp` 依赖，默认消费者为 RabbitMQ；消费开关、队列和交换机通过 `device-job.logical-disc.mq.*` 与 `spring.rabbitmq.*` 配置。MQ 监听器放在 `device-job-infrastructure`，只负责反序列化、调用 `IngestLogicalDiscFileUseCase`、确认/拒绝消息，不包含容量和状态规则。

- 队列默认单消费者、`prefetch=1`，保证同一队列内文件顺序；消费者并发度调高前必须先补共享锁。
- 非法消息（缺字段、块大小不匹配、单文件超容量、`fileId` 冲突）拒绝且不重回队列，进入死信队列。
- 数据库暂时性异常抛出，按 Spring AMQP 重试策略重投；超过重试次数进入死信队列。
- **理由**：项目当前没有 MQ 依赖，RabbitMQ 的 ack/死信语义适合文件清单类消息；适配器隔离便于后续替换 Kafka/RocketMQ。
- **备选**：在 domain 层定义通用 MQ 消费者。放弃，原因是消费者是基础设施细节，domain 只需要入盘用例。

### 4. 文件入盘用例事务内锁当前 OPEN 逻辑盘

`IngestLogicalDiscFileUseCaseImpl` 使用 `@Transactional`：

1. 校验消息 DTO，转换为 `LogicalDiscFile` 值对象；文件块大小之和必须等于 `fileSize`。
2. 按 `fileId` 查询已存在文件；相同内容直接返回幂等成功，不同内容抛出冲突异常。
3. 使用 `LogicalDiscRepository.findOpenForUpdate()` 锁定当前 `OPEN` 逻辑盘；没有则按容量策略创建。
4. 若文件可容纳，追加文件并更新 `usedBytes`，保存聚合；事务提交后发布逻辑盘事件。
5. 若文件装不下，先对当前盘 `seal()`，再创建新 `OPEN` 盘并追加文件；两个状态变更在同一事务提交。
6. 若单文件大于逻辑盘容量，抛出业务异常，不创建文件记录。

- 文件/块记录与根记录在同一事务保存；任一步失败全部回滚。
- `file_id` 设唯一索引，作为最终幂等兜底；重复消息不会重复计费容量。
- `findOpenForUpdate` 使用行锁；创建新 OPEN 盘的并发保护依赖单消费者配置，后续多实例再引入显式锁。
- **理由**：单消费者 + 行锁能以最小复杂度满足当前部署；唯一索引保证重投安全。

### 5. 满盘事件只发布一次，编排器只处理 FULL 状态

`LogicalDisc.seal()` 仅在状态为 `OPEN` 时执行，设置为 `FULL` 并添加 `LogicalDiscFullEvent`，重复调用直接返回。用例在事务提交后发布事件。`LogicalDiscBurnCoordinator` 订阅该事件，并再次读取最新状态，只有 `FULL` 且没有有效 `burnTaskId` 时才继续选盘。

- 不使用 MQ 消息直接触发刻录，避免消息重投导致重复任务。
- 事件发布沿用现有 `TransactionSynchronization.afterCommit()` 模式。
- **理由**：状态机和事件共同保证封盘/触发幂等。

### 6. 选盘和选光驱在应用层完成，按设备配对

`LogicalDiscBurnCoordinator` 在事务内执行：

1. 重新读取逻辑盘并加锁；状态不是 `FULL` 或已有有效 BURN 任务则退出。
2. 查询所有 `IN_LIBRARY` 光盘，排除已被其他逻辑盘绑定的 `discId`。
3. 查询所有 `IDLE` 光驱；按 `deviceId` 将光盘与光驱配对，只保留同一设备同时具备候选光盘和空闲光驱的组合。
4. 按 `discId` 升序、`driveId` 升序选择第一组，保证结果可重复。
5. 以 `requestId = "logical-disc-burn:" + logicalDiscId.value()` 调用 `CreateTaskUseCase.create` 创建 BURN 任务。
6. 创建成功后调用 `logicalDisc.markBurning(discId, taskId)` 并保存；光驱只保留在 BURN 任务中，提交后发布状态事件。

- 选择、绑定和任务创建在同一数据库事务中完成；任务创建失败会回滚绑定。
- `logical_disc.disc_id` 唯一索引防止两个逻辑盘绑定同一光盘；冲突时当前编排回滚，逻辑盘保持 `FULL`，下次巡检重试。
- 没有可用配对时不做任何状态变更，等待兜底巡检。
- **理由**：选盘规则需要同时读取 Disc/Drive/Task 多个聚合，属于应用层编排；domain 只负责绑定后的状态。

### 7. 扩展 BURN 任务携带可选 `logicalDiscId`，不新增任务类型

- `BurnSpec` 增加可空 `LogicalDiscId logicalDiscId`；保留两参数构造器兼容旧任务，`assign` 必须保留该字段。
- `CreateTaskCommand` 增加可选 `logicalDiscId`，`TaskResourceResolver.copy` 保留该字段；`BurnTaskCreationStrategy` 调用新的 `TaskFactory.createBurn(taskId, discId, driveId, logicalDiscId)`。
- `BurnTaskCreatedEvent` 增加可空 `logicalDiscId`；`TaskPO` / `task` 表增加可空 `logical_disc_id`，保证重启后 BURN 任务仍知道对应逻辑盘。
- `ProcessStartContext`、`ProcessContext` 增加 `logicalDiscId` 读取；`TaskExecutionContextFactory` 从 `BurnSpec` 复制。
- `BurnProcessActions.execute` 在逻辑盘非空时调用 `DeviceExecution.startBurn(DriveId, LogicalDiscId)`；接口保留旧 `startBurn(DriveId)`，新增重载默认委托旧方法。生产硬件适配器应使用逻辑盘清单解析真实刻录载荷，`DefaultDeviceOperator` 桩可继续忽略该参数。
- **理由**：BURN 已具备完整装载/刻录/归还 PM 和终态处理；新增任务类型会复制调度、执行器和前端契约。
- **备选**：新建 `LOGICAL_DISC_BURN` 任务类型。放弃，原因是任务执行路径与 BURN 相同，只会增加维护面。

### 8. 任务终态回写逻辑盘，巡检处理崩溃窗口

`LogicalDiscBurnCoordinator` 订阅 `TaskCompletedEvent`、`TaskFailedEvent`、`TaskCancelledEvent`，并用 `TaskRepository` 读取任务：

- 只处理 `taskType == BURN` 且 `BurnSpec.logicalDiscId` 非空的任务。
- 成功：`BURNING → BURNED`；失败/取消：`BURNING → BURN_FAILED`，记录错误码和原因。
- 终态任务重复事件按当前逻辑盘状态幂等处理，不重复变更。
- `@Scheduled` 兜底巡检扫描 `FULL` 未绑定任务、`BURNING` 但任务已终态、`FULL` 且资源已恢复的逻辑盘；间隔配置为 `device-job.logical-disc.sweep-interval-ms`，默认 30000ms。
- **理由**：用户要求满盘后自动衔接；事件负责快速响应，巡检负责进程崩溃和事件丢失窗口。

### 9. 持久化结构

新增迁移（下一个可用版本，当前为 V47）：

- `logical_disc`：`id`、`capacity_bytes`、`used_bytes`、`file_count`、`status`、`disc_id`（可空，唯一）、`burn_task_id`、`error_code`、`error_reason`、`create_time`、`update_time`。
- `logical_disc_file`：`id`、`logical_disc_id`、`file_id`（唯一）、`file_size`、`file_path`、`sequence_no`、`create_time`。
- `logical_disc_file_chunk`：`id`、`logical_disc_file_id`、`chunk_id`、`chunk_size`、`chunk_path`、`sequence_no`，`(logical_disc_file_id, chunk_id)` 唯一。
- `task.logical_disc_id`：可空，供 BURN 任务持久化 spec。
- 不对既有 `disc` 表增加反向字段；选盘时通过 `logical_disc.disc_id` 排除已绑定盘。

Repository 根记录 upsert，文件/块记录只在新增时插入；新文件由 `file_id` 唯一索引兜底。逻辑盘读取时组装完整文件清单供 BURN 使用。

### 10. 只读查询接口放在 trigger 层

新增 `LogicalDiscQueryController`，提供按 ID 查询和按状态查询列表；返回 `LogicalDiscVO`，包含状态、容量、已用容量、文件数量、绑定光盘和刻录任务。查询通过应用层只读服务读取 Repository，不经过写模型和领域事件，也不改变状态。前端管理页面不在本次范围。

## Risks / Trade-offs

- **[单消费者吞吐受限]** → 文件消息需要保持顺序；先以单消费者满足正确性，后续多实例时再增加数据库锁或分区键。
- **[逻辑盘聚合随文件数增长]** → 单盘文件数受容量限制；查询清单时一次性加载，若未来单盘文件数过大，再拆文件读模型。
- **[选盘只按状态 IN_LIBRARY，未校验空白盘]** → 当前 Disc 没有空白/已刻录标记；本次依赖现场光盘管理，后续可增加媒体状态。
- **[刻录失败不自动重试]** → 避免对可能已部分写入的光盘重复刻录；逻辑盘进入 `BURN_FAILED`，由人工或后续变更处理。
- **[MQ 产品未在现有技术栈中]** → 默认 RabbitMQ 适配器；若现场使用其他 broker，只需替换 infrastructure 监听器并保持 use case 不变。
- **[文件元数据与真实文件可能不一致]** → 只校验块大小之和；不访问文件存储，真实读取失败由刻录阶段暴露。

## Migration Plan

1. 新增 Flyway 迁移：逻辑盘三张表、唯一索引、`task.logical_disc_id`，不修改历史任务数据。
2. 引入 Spring AMQP 依赖和配置；默认关闭 MQ 消费，避免未配置 broker 时影响现有启动。
3. 先上线聚合、Repository、容量策略和 MQ 监听，确认新文件可持久化且旧 BURN 不受影响。
4. 再启用 `LogicalDiscBurnCoordinator` 和巡检；灰度环境先配置单设备可用光盘/光驱。
5. 回滚：关闭 MQ 和协调器开关，停止新增逻辑盘；已产生的 BURN 任务按现有流程完成；如需删表使用单独回滚迁移，不在应用启动时自动删除。

## Open Questions

- 现场 MQ 是否确认为 RabbitMQ？若不是，保留 use case/监听器接口，只替换 broker 适配器。
- 物理光盘容量是否按盘型不同？当前按统一配置；若需要按盘型，后续在 `Disc` 增加容量字段并让选盘校验。
- 单文件块数量上限和消息大小上限需要在实施时按现场文件系统/网络限制确认。
- `BURN_FAILED` 是否需要人工重试 API？本次不实现，等待后续变更明确操作语义。
