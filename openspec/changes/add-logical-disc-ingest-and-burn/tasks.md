## 1. 领域模型

- [x] 1.1 新增 `LogicalDiscId`、`LogicalDiscStatus`（OPEN/FULL/BURNING/BURNED/BURN_FAILED）、`LogicalDiscFile`（含 `logicalDiscId`，`fileId`/`chunkId` 为 Long）、`LogicalDiscChunk` 值对象/子实体
- [x] 1.2 新增 `LogicalDisc` 聚合，维护容量、已用容量、文件数、物理盘/任务绑定和错误信息
- [x] 1.3 在聚合内实现容量校验、追加文件、封盘、标记刻录中/成功/失败，保证状态迁移幂等
- [x] 1.4 新增 `LogicalDiscFullEvent` 及必要的状态事件，封盘事件只添加一次
- [x] 1.5 新增 `LogicalDiscRepository` 端口，包含按 ID 查询、查询当前 OPEN 并加锁、绑定查询和保存
- [x] 1.6 新增 `LogicalDiscCapacityPolicy`，按配置的物理容量和可用比例计算逻辑容量，默认 80%

## 2. BURN 任务兼容扩展

- [x] 2.1 扩展 `BurnSpec`：增加可空 `LogicalDiscId`，保留两参数构造器，`assign` 时保留该字段
- [x] 2.2 扩展 `CreateTaskCommand` 和 `TaskResourceResolver.copy`，透传可选 `logicalDiscId`
- [x] 2.3 扩展 `TaskFactory` 和 `BurnTaskCreationStrategy`，自动刻录使用带 `logicalDiscId` 的 BURN 创建方法
- [x] 2.4 扩展 `BurnTaskCreatedEvent`，增加可空 `logicalDiscId`，旧调用保持为空
- [x] 2.5 扩展 `ProcessStartContext`、`ProcessContext`、`TaskExecutionContextFactory`，从 `BurnSpec` 读取并传递 `logicalDiscId`
- [x] 2.6 扩展 `DeviceExecution.startBurn` 重载，保留旧方法；`DeviceExecutionImpl` 和 `DefaultDeviceOperator` 保持可编译的桩行为
- [x] 2.7 `BurnProcessActions.execute` 在逻辑盘非空时调用带 `logicalDiscId` 的刻录方法

## 3. 持久化

- [x] 3.1 新增 Flyway `V48__logical_disc.sql`：`logical_disc`、`logical_disc_file`、`logical_disc_file_chunk` 及唯一索引
- [x] 3.2 在 `task` 表增加可空 `logical_disc_id`，供 BURN 任务重启后恢复逻辑盘关联
- [x] 3.3 新增 `LogicalDiscPO`、`LogicalDiscFilePO`、`LogicalDiscFileChunkPO` 和 `TaskPO.logicalDiscId`
- [x] 3.4 新增 MyBatis-Plus Mapper 与 Converter，完成聚合、文件、文件块和 PO 的双向映射
- [x] 3.5 实现 `LogicalDiscRepository`：根记录 upsert、文件/块独立追加、OPEN 行锁查询、绑定 ID 查询
- [x] 3.6 扩展 `TaskConverter`，持久化和恢复 `BurnSpec.logicalDiscId`
- [x] 3.7 新增 `V49__drop_logical_disc_drive_id.sql`，移除逻辑盘上的光驱字段（兼容已执行 V48 的环境）
- [x] 3.8 新增 `V50__logical_disc_file_count.sql`，增加逻辑盘文件计数并回填历史数据
- [x] 3.9 新增 `V51__logical_disc_numeric_ids.sql`，将 `file_id`、`chunk_id` 改为 BIGINT

## 4. MQ 文件接入

- [x] 4.1 在 `device-job-type` 新增文件消息 DTO 和文件块 DTO，字段与外部契约一致
- [x] 4.2 在 `device-job-infrastructure` 引入 Spring AMQP，新增 MQ 配置、队列/交换机/死信队列声明
- [x] 4.3 新增 MQ 监听器，反序列化消息并调用 `IngestLogicalDiscFileUseCase`
- [x] 4.4 实现消息校验：必填字段、块 ID 唯一、块大小为正、块大小之和等于 `fileSize`、单文件不超过逻辑容量
- [x] 4.5 实现 `fileId` 幂等：相同内容直接成功，不同内容记录冲突；数据库唯一索引兜底
- [x] 4.6 实现入盘事务：锁定当前 OPEN 逻辑盘，装不下时先封盘再开新盘，容量与文件记录同事务保存
- [x] 4.7 在事务提交后发布逻辑盘事件，非法消息拒绝且不重回队列，暂时性异常按重试策略处理
- [x] 4.8 通过 `device-job.logical-disc.mq.enabled` 控制监听器启用，默认不影响现有启动

## 5. 封盘、选盘与刻录编排

- [x] 5.1 新增 `LogicalDiscBurnCoordinator`，订阅 `LogicalDiscFullEvent` 并重新校验逻辑盘状态
- [x] 5.2 实现候选资源配对：同一设备上 `IN_LIBRARY` 且未绑定的光盘 + `IDLE` 光驱，按确定性顺序选择
- [x] 5.3 在同一事务中完成绑定、创建带 `logicalDiscId` 的 BURN 任务、更新逻辑盘为 `BURNING`
- [x] 5.4 使用 `requestId = logical-disc-burn:{logicalDiscId}` 保证重复触发不创建重复任务
- [x] 5.5 资源不足时保持 `FULL` 不做部分绑定；绑定冲突时回滚并在下次巡检重试
- [x] 5.6 订阅 `TaskCompletedEvent`、`TaskFailedEvent`、`TaskCancelledEvent`，按 `BurnSpec.logicalDiscId` 回写 `BURNED`/`BURN_FAILED`
- [x] 5.7 新增兜底巡检，处理 `FULL` 未绑定、`BURNING` 但任务已终态、资源恢复后的逻辑盘
- [x] 5.8 新增 `device-job.logical-disc.sweep-interval-ms` 配置，默认 30000ms

## 6. 只读查询接口

- [x] 6.1 新增逻辑盘查询服务，返回状态、容量、已用容量、文件数量和绑定/任务信息
- [x] 6.2 新增 `LogicalDiscVO` 和 `LogicalDiscQueryController`，提供按 ID 查询和按状态查询列表
- [x] 6.3 确认查询接口不改变逻辑盘状态、不触发选盘或刻录

## 7. 配置与验证

- [x] 7.1 在 `application.yml` 或环境配置中增加逻辑盘容量、MQ 开关、队列和巡检间隔配置
- [x] 7.2 确认手工 BURN 不传 `logicalDiscId` 时仍按原流程创建和执行
- [x] 7.3 执行 `.\mvnw.cmd -pl device-job-app -am -DskipTests compile`，确保回滚后的工作树可编译
- [x] 7.4 执行 `openspec validate add-logical-disc-ingest-and-burn`
- [x] 7.5 当前阶段不新增、不修改、不运行测试；后续用户明确授权后再补逻辑盘与 MQ 测试
