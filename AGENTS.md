# Device-Job — Agent Guide

## Language

- 所有回复使用中文
- 代码注释使用中文；类名/方法名/变量名保持英文
- 值对象统一使用 `record + @Builder`；聚合/实体使用 `class` + Lombok，不要用普通 class 表达值对象

## 异常约定

- **参数错误**使用 `IllegalArgumentException`：空值、空白字符串、非法 ID、非正数、格式错误、缺少必填字段、非法枚举值。
- **业务规则违反**使用 `DomainException`（`org.dxy.domain.exception.DomainException`）：状态迁移非法、资源冲突、容量不足、配置已冻结、跨聚合业务约束不满足。
- `IllegalStateException` 只保留给技术/编程错误，不用来表达业务拒绝。
- **不要机械替换**：逐处判断“参数本身是否合法”。参数校验不得改成 `DomainException`，业务规则也不得继续用 `IllegalArgumentException` 掩盖。
- 新增具体业务异常必须继承 `DomainException`，保留自身语义，例如 `DiscSerialNumberConflictException`。
- 应用层命令参数校验仍用 `IllegalArgumentException`；领域抛出的 `DomainException` 直接向上传播，不重复包装。
- 保留示例：`BurnSpec` 缺少光盘/光驱 ID → `IllegalArgumentException`；`LogicalDisc` 剩余容量不足 → `DomainException`。

## Project

Java 17 / Spring Boot 3.5.0 / Maven 多模块；DDD + 六边形架构，事件驱动 + 定时兜底巡检。包根 `org.dxy`。

- `README.md` / `README.en.md` 已过期（仍写 `device-job-application`、`CommandDispatcher`、`ProcessStep`、
  `TaskReadSyncListener`）。以源码和本文件为准。
- 没有 CI/CD；`device-job-admin/.github` 只有 RuoYi 的 FUNDING 模板，不是流水线。

## Modules

| Module | Role |
|--------|------|
| `device-job-type` | 请求 DTO、`*PO`、VO、`R`、`TaskResult`、逻辑盘 MQ 消息 |
| `device-job-domain` | 聚合（`Task`、`Disc`、`Drive`、`Magazine`、`Device`、`LogicalDisc`、`File`、`Bucket`、`OperationStrategy`）、值对象（含 `DeviceResult`）、`TaskSpec`、事件、端口、`TaskType`/`TaskStatus` |
| `device-job-case` | 应用层：`*UseCase`、查重/幂等、跨聚合编排、第三方端口调用、事务边界、afterCommit 事件发布；`TaskScheduler`/`TaskExecutor`、Policies、Process Manager、逻辑盘编排 |
| `device-job-infrastructure` | 仓储/设备适配器、MyBatis-Plus、WebSocket、RabbitMQ、对象存储 |
| `device-job-trigger` | `TaskController`、`DeviceController`、`ProcessController`、`BucketController`、`StrategyController`、`LogicalDiscQueryController`、`FileStatusQueryController` |
| `device-job-app` | Spring Boot main、配置、Flyway migrations、`ProcessWatchdog` |
| `device-job-admin` | 独立 RuoYi admin；不属于 DDD core |

`device-job-ui` 是 Vue 3 / Vite 前端，不是 Maven module。

## Architecture

### 执行粒度原则

1. **单聚合原子动作 → 聚合方法 + `DeviceExecution` 端口**
2. **跨聚合规则 → 领域服务**（如 `DiscMoveDomainService`），不访问 Repository/EventBus/事务
3. **多领域服务编排 → 应用层**（`TaskScheduler` / `TaskExecutor` / UseCase）

单一 Guava `EventBus`。`GuavaConfig` 在所有 singleton 就绪后注册每个 `EventListener` bean；
订阅方法用 `@Subscribe`。聚合只通过 `pullEvents()` 发布事件；创建任务/逻辑盘在事务提交后投递。

```text
TaskScheduler 按 TaskType 选 TaskExecutor
  ├─ Burn/Scan/MigrateTaskExecutor → ProcessManager（persist ProcessInstance）
  ├─ MoveTaskExecutor → MoveTaskHandler → DiscMoveDomainService（不写 ProcessInstance）
  ├─ 设备动作执行器 → DeviceActionTaskHandler / 手动 UseCase
  └─ CleanTaskExecutor → ObjectStorage
```

### 应用层职责

应用层（`device-job-case`）只做编排和边界控制，不承载领域规则。`*UseCase`、Coordinator、`TaskExecutor`、
ProcessManager 的职责固定为以下五类。

#### 1. 查重与幂等

- 先按业务幂等键查询既有结果，再决定是否继续：`Task.requestId`（`Idempotency-Key`）、`File.fileId`、
  按 `strategyId` 查找 OPEN 逻辑盘、桶/策略唯一性等。
- 幂等命中时直接返回既有结果或跳过，不重复创建任务、逻辑盘、文件块或重复发布事件。
- 唯一性预检查放应用层（如桶名、桶-策略 1:1、光盘序列号），数据库唯一索引作为并发兜底。
- 查重和幂等属于应用层职责，不要放到 Controller，也不要塞进聚合。

#### 2. 编排

- 按业务顺序调用领域服务、聚合方法和 Repository/设备端口，例如 `CreateTaskUseCase`、
  `IngestLogicalDiscFileUseCaseImpl`、`LogicalDiscBurnCoordinator`、`StrategyCleanupCoordinator`。
- 选择具体实现：`TaskExecutorRegistry`、`TaskCreationStrategyRegistry`、`TaskFactory`、
  BURN/SCAN/MIGRATE 流程定义。
- 跨聚合流程由应用层协调，负责“先后顺序 + 参数转换 + 结果收敛 + 失败分支”。
- 应用层只编排，不写“当前状态是否允许操作”的领域规则；这类规则放聚合或领域服务。

#### 3. 调用第三方接口

- 统一通过领域端口调用外部能力：`DeviceExecution`、`ObjectStorage`、`FileCleanupPort`、MQ、Repository 等。
- 应用层负责调用时机、参数组装、结果判断、失败重试/补偿/转人工；第三方 SDK 类型和协议细节留在
  Infrastructure 适配器。
- 领域层不直接访问第三方系统、Spring 容器或硬件 SDK。
- 外部副作用尽量放在事务提交后；必须与数据库状态一致的场景由应用层决定回滚、重试或标记人工处理。

#### 4. 发布事件

- 聚合只通过 `pullEvents()` 暴露事件，应用层负责发布时机和投递。
- 创建任务/逻辑盘、任务终态、归档状态等事件必须在事务提交后（`afterCommit`）投递到 `EventBus`。
- 应用层可以合并或筛选待发布事件，但不得修改事件语义。
- Repository 和 Controller 不直接发布领域事件。

#### 5. 事务控制

- 事务边界在 UseCase / Coordinator / TaskExecutor 入口，使用 `@Transactional` 或 `TransactionTemplate`。
- 一个用例一个事务；领域层、Repository 和 Controller 不管理事务。
- 事务内只做数据库状态变更；硬件动作、对象存储、MQ 等外部副作用放在事务提交后或通过幂等键/补偿处理。
- 失败时由应用层决定回滚、转人工或重试；**没有 LIFO 反向补偿**，不要重新引入。

#### 应用层不做什么

- 不写领域不变量、状态机和业务约束（放聚合/领域服务）。
- 不直接操作 Mapper/PO（通过 Repository 端口）。
- 不解析 HTTP 请求、不组装响应（Controller 负责）。
- 不硬编码设备协议、第三方 SDK 或文件系统实现（Infrastructure 负责）。
- 不在用例中直接调用 Controller 或 Trigger 层，避免反向依赖。

### 调度与执行

- `cases/dispatch/TaskScheduler` 是唯一调度入口：订阅各 `*TaskCreatedEvent`（CLEAN 例外，见 Gotchas）
  和终态事件，通过 `TaskExecutorRegistry` 执行。
- 按设备串行：`dispatchingDevices` 防重入；设备忙碌判断为“存在 RUNNING Task 或 RUNNING
  `ProcessInstance`”，没有物理 `Device` 锁字段。
- `TaskScheduler` Bean 名固定为 `deviceTaskScheduler`，`@Order(100)`；`TaskTerminationPolicy`
  `@Order(0)`，先释放资源再调度下一个任务。
- 启动 `recoverPending()` 清理孤立 `RUNNING` 任务并重新调度 `PENDING`；`@Scheduled sweep()`
  每 30s 兜底（`device-job.scheduler.sweep-interval-ms`）。
- 所有 `TaskType` 共用 `TaskExecutor` 契约：`supports(TaskType)` + `execute(Task)`。
- 六个原设备动作执行器（开/关盘匣、取/放盘、弹出/收回抽片）复用 `DeviceActionTaskHandler`；
  转筒、机械手、清故障执行器直接调用手动 UseCase，并用 `TaskExecutorSupport.finish` 收敛终态。
- `BurnTaskExecutor` / `ScanTaskExecutor` / `MigrateTaskExecutor` 包装 PM；PM 只是执行器内部步骤引擎，
  不是任务分类或调度入口。`TaskDispatcher` 已删除，不要恢复按任务类别的调度分支。
- Burn/Scan/Migrate PM 持久化 `ProcessInstance`（`process_instance`），带 `inFlightAction`、deadline、retry。
  `inFlightAction` 非空的崩溃实例转 `MANUAL_REQUIRED`，不自动重放硬件动作。
- `ProcessWatchdog` 定期标记超时 PM 实例（`device-job.process.watchdog-interval-ms`，默认 60s）；
  `ProcessController` 提供只读查询。
- `TaskTerminationPolicy` 只做任务终态和资源释放；**没有 LIFO 反向补偿**。
- Policies：`TaskTerminationPolicy`、`StateSyncPolicy`、`HardwareFactPolicy`、`ResourceDiscoveryPolicy`、
  `ExplicitResourcePolicy`、`FileArchiveStatePolicy`。
- `DeviceStateCommandHandler` 是唯一设备/资源状态命令处理器。

### 任务创建

- `CreateTaskUseCase.create(CreateTaskCommand)` 是唯一创建入口，`@Transactional`，保存后 afterCommit 发事件。
- 用例生成 `TaskId`、校验设备激活、按 `Idempotency-Key` 请求头做幂等、选择策略、保存并发布事件。
- 宿主设备解析：优先 `deviceId`，否则由 `driveId` 反查；CLEAN 走 `fileId → logicalDisc → disc → device`。
- `TaskResourceResolver` 校验资源 ID，并补全 MOVE/PLACE 的缺失资源；不要把这些逻辑放到 Controller。
- `TaskCreationStrategyRegistry` 按 `TaskType` 选择策略（当前每个 `TaskType` 一个）；
  策略只调用对应 `TaskFactory.createXxx`。`TaskFactory` 是唯一任务构造器，`Task` 没有静态创建方法。
- `CreateTaskCommand` 不携带 `taskId`（ID 只能在应用层生成），但携带 `logicalDiscId`、`fileIds`；
  `requestId` 来自 `Idempotency-Key`。
- `TaskController` 每种任务一个 typed request DTO 和一个端点；包含 `/api/tasks/file/clean`（CLEAN）和
  `/api/tasks/drive/return`（MOVE，只传 `driveId`，由 resolver 解析光盘）。没有 `/api/tasks/device-action`。
- `DeviceController` 只做设备列表/详情/添加/删除/激活；设备控制统一走任务接口，禁止新增同步控制端点。

### Task Model

`Task` 只保留：`taskId`、`spec`、`deviceId`、`status`、`errorCode`、`errorReason`、`requestId`。
`spec` 是 sealed `TaskSpec`；`DiscDriveSpec` 覆盖 BURN/SCAN/MIGRATE/MOVE。资源全部是 ID，
**不要把其他聚合对象引用写入 TaskSpec**。

- `TaskType` / `TaskStatus` 在 `org.dxy.domain.model.vo`，不在 `device-job-type`。
- `TaskType`：BURN/SCAN/MIGRATE/MOVE、OPEN/CLOSE_MAGAZINE、PICK/PLACE_DISC、EJECT/RETRACT_TRAY、
  ROTATE/HOME_DRUM、MOVE/HOME_ROBOT_ARM、CLEAR_ROBOT/DRIVE_FAULT、CLEAN。
- `TaskStatus`：`PENDING → RUNNING → SUCCESS/FAILED/CANCELLED`；创建即 `PENDING`，
  `TaskScheduler` 调用 `Task.start()`；`Task.isTerminal()` 判断终态。
- 每个设备任务使用独立 `*TaskCreatedEvent`（如 `OpenMagazineTaskCreatedEvent`、`CleanTaskCreatedEvent`）；
  不存在通用 `DeviceActionTaskCreatedEvent`。

### Disc 状态

- `DiscStatus` 是物理状态；`DiscAvailability` 是业务可用性（PENDING/AVAILABLE/DISABLED）。
- `DiscCode` 是系统登记的业务编码，`DiscSerialNumber` 是底层设备刻录后返回的介质序列号，两者不要混用。
  一张光盘只能绑定一个序列号；序列号冲突抛 `DiscSerialNumberConflictException`。
- 型号由人工登记，`DiscModel` 只有 `model/capacity/usableCapacity` 三个业务字段
  （如 `BD_R_25G` / 25G / 22G）；`Disc` 不保存容量字段，也不要单独登记容量。
  `model` 未登记或 `DISABLED` 的光盘不参与 BURN 分配；`findAvailable()` 只返回
  `AVAILABLE` 且型号非空的光盘。BURN 选盘还要求
  `usableCapacity - usedCapacity >= logicalDisc.usedBytes`。

### 文件桶 / 作业策略

- 层级固定为 `Bucket → OperationStrategy → LogicalDisc`：一个桶绑定一个策略（1:1），一个策略产生多个逻辑盘。
- `Bucket` 只有 `bucketId`、`bucketName`；`bucketName` 是值对象 `BucketName`，全局唯一、创建后不可修改，
  桶永久不允许删除。接口为 `GET /api/buckets`、`GET /api/buckets/{id}`、`POST /api/buckets`。
- `BucketName` 规则：3-63 字符；仅小写字母、数字、`-`、`.`；以字母或数字开头和结尾；不能包含 `..`、`-.`、`.-`；
  不能是 IP 地址形式。全局唯一由应用层预检查 + 数据库唯一索引保证，值对象只保证格式。
- `OperationStrategy` 保存 `bucketId`（唯一索引），绑定设备、固定一个 `DiscModel`，配置 `BurnPolicy` / `CleanPolicy` /
  `MigrateReturnMode`；没有启用/停用状态。
- `OperationStrategy` 持有 `Set<MagazineId>`，创建和更新都接收完整集合并整体替换；创建时必须至少绑定一个盘匣。一个盘匣可被多个策略绑定。
- 策略在产生第一个逻辑盘之前可以任意修改；`update` 先锁策略行，再按 `logicalDiscRepository.existsByStrategyId` 判断，
  已产生逻辑盘则拒绝修改。要换配置只能新建桶 + 策略。
- `LogicalDisc` 只保存 `strategyId`，不保存设备、型号、模式等策略快照；`capacityBytes` 创建时由策略型号
  `usableCapacity` 推导并固化。执行时按 `strategyId` 读取策略当前配置和盘匣集合。
- 定时模式用 cron + `StrategyScheduleSweeper` 巡检；`nextRunAt` 只是持久化调度状态，不在聚合中。
- 自动清理走 `FileCleanupPort` 异步请求，不创建占用设备队列的 CLEAN 任务；手动 CLEAN 仍保留。
- MIGRATE 的 `KEEP_DISC` 会在回迁后保留光盘在光驱；后续回迁复用，人工还盘仍走 MOVE。

### 逻辑盘 / 文件归档

- 入盘入口只有 RabbitMQ：`FileDto`（携带 `bucketName`）→ `IngestLogicalDiscFileUseCaseImpl`；
  按 `fileId` 全局幂等，`bucketName → Bucket → OperationStrategy` 解析策略。
  文件块允许跨逻辑盘：`LogicalDiscAllocationService` 按当前盘剩余容量分配可容纳的前缀块，应用层只在盘间循环编排，
  放不下的块进入下一张逻辑盘；桶不存在或桶未绑定策略时拒绝消息。MQ 默认关闭（`device-job.logical-disc.mq.enabled=false`）。
- `LogicalDiscBurnCoordinator` 订阅 `LogicalDiscSealedEvent` 和 BURN 终态事件：通过 `LogicalDisc.strategyId` 读取策略，
  从策略绑定的盘匣中选空闲光盘+光驱，以 `requestId=strategy-burn:<logicalDiscId>:<discId>` 幂等创建 BURN 任务；另有 30s 巡检。
- `LogicalDisc` 状态只有 `OPEN / SEALED / COMPLETED`：刻录期间保持 `SEALED`，任务成功时 `markCompleted()`，
  失败/取消时保持 `SEALED` 供换盘重试。**不保存 `burnTaskId`**：任务通过 `Task.spec.logicalDiscId` 单向引用逻辑盘；
  逻辑盘事件只表达封盘和完成，不携带任务 ID。
- 逻辑盘的 `strategyId` 和 `capacityBytes` 合并为值对象 `LogicalDiscSpec`，在创建时一次性确定；
  容量由策略型号 `usableCapacity` 推导，之后不可变。聚合根对外只暴露 `getStrategyId()` / `getCapacityBytes()`。
- 自动清理按 `COMPLETED` 逻辑盘处理；`LogicalDiscArchivedEvent` 仍是 `AFTER_BURN` 清理的触发点，确保文件归档状态已收敛。
- `File` 是唯一文件聚合（文件整体信息、`online`/`archived`），映射 `logical_disc_file`；
  文件块不进入聚合，按需读写 `logical_disc_file_chunk`。文件与逻辑盘是多对多：`FileBlock` 是实体（`blockId`、
  `logicalDiscId`、`fileId`、`blockSize`、`allocatedSize`、`logicalOffset`），通过块上的 `logicalDiscId`
  表达物理存储映射，`File` 不再保存单一逻辑盘 ID。
- `logical_disc_file.cross_disc` 是文件主状态：`true` = 跨盘文件，`false` = 单盘文件。
  `file_cross_disc(file_id, logical_disc_id)` 是冗余索引表，只记录跨盘文件涉及的逻辑盘，用于快速定位，
  避免查询文件块大表；普通文件没有记录。块映射仍表达文件块的实际存储位置。
- `BlockSize` 是文件块原始数据大小的值对象，负责推导 64KB 对齐后的 `allocatedBytes`；
  `BlockLocation` 把“所属逻辑盘 + 起始地址”组合为值对象。`FileBlock` 只保存
  `BlockSize` 和 `BlockLocation`，不再直接处理大小计算或散落的盘/地址字段。
- `LogicalDiscAllocationService` 只负责顺序追加和容量截断：按当前盘剩余容量分配可容纳的前缀块，
  `nextOffset = logicalOffset + blockSize.allocatedBytes()`；文件块可跨多个逻辑盘。
  `LogicalDiscRepository` 只维护逻辑盘根状态，不要再引入 `LogicalDiscFile`。
- `FileArchiveStatePolicy` 在 BURN 成功后归档文件，但文件跨盘时只有所有块所在逻辑盘都已完成才允许归档；
  CLEAN 只允许清理已归档文件，通过 `ObjectStorage` 删除在线副本。
- 查询接口：`GET /api/buckets`、`GET /api/buckets/{id}`、`GET /api/strategies`、`GET /api/logical-discs`、
  `GET /api/logical-discs/{id}`、`GET /api/files/{id}`。

### Persistence / Query

- `task` / `process_instance` / 资源表通过 MyBatis-Plus 持久化；Flyway 在
  `device-job-app/src/main/resources/db/migration`，当前 head `V66`，新增迁移从 `V67` 开始。
  Flyway 配置为 `out-of-order: true`、`validateOnMigrate: false`，不要改历史迁移。
- `V42` 已删除全部旧读模型视图；查询直接读写侧 PO 并在应用层组装 VO。不要新增 `*ViewPO`、
  `*ViewListener` 或投影表。`TaskConverter` 负责 `TaskSpec` ↔ `TaskPO`；`TaskPO` 另存
  `logicalDiscId` / `fileIds`。
- 关键迁移：`V44` 删除 `device.lock_owner_task_id`；`V45` 删除 `magazine.slots`；`V46` 列号 1 基；
  `V47` `task.request_id` 唯一索引；`V48`–`V52` 逻辑盘/文件/文件块、文件归档列、
  `task.logical_disc_id/file_ids`；`V53` 文件块 `logical_disc_file_chunk.allocated_size` /
  `logical_offset` 按 64KB 对齐回填（同时重算 `logical_disc.used_bytes`）；`V54` 增加
  `disc.model/used_capacity/availability`（标称/可写容量都不入库，由型号推导）；`V55` 增加
  `operation_strategy` / `strategy_magazine_binding`、`task.migrate_return_mode`、
  `logical_disc_file.cleanup_requested`；`V56` 增加 `disc.serial_number`；`V57` 增加 `file_bucket`、
  `operation_strategy.bucket_id` 唯一索引，并删除逻辑盘上的策略快照列（只保留 `strategy_id`）；
  `V58` 删除 `logical_disc.burn_task_id`；`V59` 把逻辑盘历史状态收敛为 `OPEN/SEALED/COMPLETED`；
  `V60` 删除逻辑盘上的 `error_code/error_reason`（错误属于任务/读模型）；`V61` 把逻辑盘归属下沉到
  `logical_disc_file_chunk.logical_disc_id`，并从 `logical_disc_file` 删除 `logical_disc_id/sequence_no`；
  `V62` 删除 `logical_disc_file.cleanup_requested`（清理幂等由请求 ID 保证）；`V63`/`V64` 增加文件跨盘状态，
  `V65` 新增 `file_cross_disc` 冗余索引表，`V66` 恢复并保留 `logical_disc_file.cross_disc` 主状态。
- 首屏/降级用 `GET /api/devices`（摘要）和 `GET /api/devices/{id}`（完整 `DeviceVO`）；
  实时设备状态必须走 WebSocket。

### WebSocket

- `ws://<host>/ws/devices`，原生 WebSocket + JSON，无 STOMP/SockJS。
- 入站 `subscribe` / `unsubscribe` / `resync`；订阅成功立即回 `snapshot`，之后 `event` 驱动动画，
  `snapshot` 是完整 `DeviceVO`，事件后约 150ms 合并补发快照。
- 报文带每设备 `seq`；客户端负责去重、缺口检测和 `resync` 校准。前端不要用 `setInterval` 轮询设备状态。
- 服务端：`infrastructure/ws/`；wiring 在 `app/config/WebSocketConfig`。

## Commands

- **当前阶段：除非用户明确要求，不运行、不修改任何测试。**
- 构建（不跑测试）：`.\mvnw.cmd -pl device-job-app -am -DskipTests compile`
- 全量构建：`.\mvnw.cmd clean test`。`mvn` 不在 PATH，必须用 wrapper（Maven 3.9.9 / Java 17）。
- 单测：`.\mvnw.cmd -pl device-job-case -am test "-Dtest=CreateTaskUseCaseImplTest"`；
  PowerShell 中给 `-D...` 加引号。
- 删除/重命名类后执行 `clean test-compile`，避免 `target/classes` 残留导致假编译通过。
- Dev run：先 `.\mvnw.cmd -pl device-job-app -am -DskipTests install`，再
  `.\mvnw.cmd -pl device-job-app spring-boot:run "-Dspring-boot.run.profiles=dev"`（8081）。
- Dev DB：`jdbc:mysql://127.0.0.1:3306/device-job`，`root`/`123456`；Flyway 启动自动迁移。
- 前端：`cd device-job-ui; npm install; npm run dev`（8848）。无测试脚本；校验用
  `npm run type:check` / `npm run lint:eslint`。开发代理 `/devicejob` → `localhost:8081` 并剥离前缀。

## Gotchas

- `DefaultDeviceOperator` 和 `DefaultObjectStorage` 都是 stub，硬件/对象存储动作直接返回成功；接真实实现时替换。
- 手动设备 UseCase（`EjectTray`/`RotateDrum`/`OpenMagazine`/`Home*`/`Clear*Fault`）内部同步，
  硬件成功后才更新聚合/发事件；它们只由任务执行器调用，没有同步 HTTP 控制入口。
- `DiscMoveDomainServiceImpl` 失败时只逆序关闭盘匣/收回抽片，不搬运已捡起的光盘；不要重新引入完整 LIFO 补偿。
- `MOVE` 不使用 `process_instance`；历史 MOVE 行需要人工处理。PM 中 `inFlightAction` 非空只转人工，不重放。
- 新增任务类型必须同时补：`TaskType`、`TaskSpec`、`TaskFactory` 方法、`TaskCreationStrategy`、
  `TaskExecutor`、typed request DTO、`TaskController` 端点，并在 `TaskScheduler` 加 `@Subscribe`。
  `CLEAN` 目前没有订阅 created 事件，只能靠启动恢复/30s sweep 的 PENDING 扫描启动。
- 资源只能通过 ID 关联；TaskSpec 不持有其他聚合对象。不要给 `CreateTaskCommand` 加 `taskId`，
  也不要在 Controller 生成任务 ID。
- `businessSource` 已移除，不要重新引入。`device-job-api` 已不存在，DTO/PO/VO 在 `device-job-type`。
- OpenSpec：`openspec/changes/*`；命令在 `.opencode/commands/opsx-*`，skills 在 `.opencode/skills/openspec-*`。
