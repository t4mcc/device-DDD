# Device-Job — Agent Guide

## Language

- 所有回复使用中文
- 代码注释使用中文；类名/方法名/变量名保持英文

## Project

Java 17 / Spring Boot 3.5.0 / Maven multi-module DDD + hexagonal architecture.
工业光盘任务调度系统：事件驱动 + 定时兜底巡检。Package root `org.dxy`。

## Modules

| Module | Role |
|--------|------|
| `device-job-type` | 请求 DTO、`*PO`、VO、`R`、`DeviceResult` |
| `device-job-domain` | 聚合（`Task`、`Disc`、`Drive`、`Magazine`、`Device`）、子实体、命令、事件、端口、`TaskSpec`、`TaskType`/`TaskStatus` |
| `device-job-case` | `*UseCase`、`TaskCreationStrategy`、`TaskScheduler`、`TaskExecutor`、Policies、Process Managers |
| `device-job-infrastructure` | Adapter、Repository、MyBatis-Plus、`*ViewListener`、WebSocket、设备驱动 |
| `device-job-trigger` | `TaskController`、`DeviceController`、`DeviceQueryController` |
| `device-job-app` | Spring Boot main、配置、Flyway migrations |
| `device-job-admin` | 独立 RuoYi admin；不属于 DDD core |

`device-job-ui` 是 Vue 3 / Vite 前端，不是 Maven module。

## Architecture

### 执行粒度原则

1. **单聚合原子动作 → 聚合方法 + `DeviceExecution` 端口**
2. **跨聚合规则 → 领域服务**（如 `DiscMoveService`），不访问 Repository/EventBus/事务
3. **多领域服务编排 → 应用层**（`TaskScheduler` / `TaskExecutor` / UseCase）

Single Guava `EventBus`。`GuavaConfig` 在所有 singleton 就绪后注册每个 `EventListener` bean；
订阅方法用 `@Subscribe`。聚合只通过 `pullEvents()` + `eventBus.post` 发布事件。

### 任务调度与执行

- `case/dispatch/TaskScheduler` 是唯一调度入口：订阅所有 `*TaskCreatedEvent` 和终态事件，
  通过 `TaskExecutorRegistry` 执行。
- `TaskScheduler` 按设备串行：用 `dispatchingDevices` 防重入，并用“运行中 Task / RUNNING
  `ProcessInstance`”判断设备是否忙碌；没有物理 `Device` 锁字段。
- `TaskScheduler` Bean 名固定为 `deviceTaskScheduler`，`@Order(100)`；`TaskTerminationPolicy`
  `@Order(0)`，先释放资源再调度下一个任务。
- 启动时 `TaskScheduler.recoverPending()` 清理孤立 `RUNNING` 任务并重新调度 `PENDING`；
  `@Scheduled sweep()` 每 30s 兜底巡检（可配置 `device-job.scheduler.sweep-interval-ms`）。
- 所有 `TaskType` 使用同一个 `TaskExecutor` 契约：`supports(TaskType)` + `execute(Task)`。
- `MoveTaskExecutor` 委托 `MoveTaskHandler` → `DiscMoveService`；MOVE 不写 `process_instance`。
- `BurnTaskExecutor` / `ScanTaskExecutor` / `MigrateTaskExecutor` 包装现有 PM；
  PM 只作为执行器内部步骤引擎，不是任务分类或调度入口。
- 六个原设备动作执行器（开/关盘匣、取/放盘、弹出/收回抽片）复用 `DeviceActionTaskHandler`；
  转筒、机械手、清故障执行器直接调用手动 UseCase，并通过 `TaskExecutorSupport.finish` 收敛终态。
- `TaskDispatcher` 已删除，不要再引入按任务类别的调度分支。
- Transfer PM 持久化 `ProcessInstance`（`process_instance`），带 `inFlightAction`、deadline、retry。
  `inFlightAction` 非空的崩溃实例转 `MANUAL_REQUIRED`，不自动重放硬件动作。
- `ProcessWatchdog` 定期标记超时 PM 实例；`ProcessQueryController` 提供只读查询。
- `TaskTerminationPolicy` 只做任务终态和资源释放；**没有 LIFO 反向补偿**。
- Policies：`TaskTerminationPolicy`、`StateSyncPolicy`、`HardwareFactPolicy`、
  `ResourceDiscoveryPolicy`、`ExplicitResourcePolicy`。
- `DeviceStateCommandHandler` 是唯一设备/资源状态命令处理器。

### 任务创建

- `CreateTaskUseCase.create(CreateTaskCommand)` 是唯一创建入口，`@Transactional`，
  保存后在事务提交后发布事件。
- 用例生成 `TaskId`、校验设备激活、按 `Idempotency-Key` 请求头做幂等、选择策略、
  保存并发布事件。
- `TaskResourceResolver` 校验资源 ID，并补全 MOVE/PLACE 的缺失资源；不要把这些解析逻辑放到 Controller。
- `TaskCreationStrategyRegistry` 按 `TaskType` 选择 16 个 `TaskCreationStrategy` 之一。
- 策略只调用对应 `TaskFactory.createXxx`；`TaskFactory` 是唯一任务构造器，`Task` 没有静态创建方法。
- `CreateTaskCommand` 不携带 `taskId`；ID 只能在应用层生成。`requestId` 来自 `Idempotency-Key`。
- `TaskController` 每种任务一个 typed request DTO 和一个端点；没有 `/api/tasks/device-action`。
  `/api/tasks/drive/return` 映射为 `MOVE`，只传 `driveId`，由 `TaskResourceResolver` 解析光盘。
- `DeviceController` 只做设备列表/详情/添加/删除/激活；设备控制统一走任务接口，
  禁止新增同步控制端点。

### Task Model

`Task` 只保留：`taskId`、`spec`、`deviceId`、`status`、`errorCode`、`errorReason`、`requestId`。
`spec` 是 sealed `TaskSpec`，资源全部是 ID；**不要把其他聚合对象引用写入 TaskSpec**。

- `TaskType` / `TaskStatus` 在 `org.dxy.domain.model.vo`，不在 `device-job-type`。
- `TaskType`：BURN/SCAN/MIGRATE/MOVE、OPEN/CLOSE_MAGAZINE、PICK/PLACE_DISC、
  EJECT/RETRACT_TRAY、ROTATE/HOME_DRUM、MOVE/HOME_ROBOT_ARM、CLEAR_ROBOT/DRIVE_FAULT。
- `TaskStatus`：`PENDING → RUNNING → SUCCESS/FAILED/CANCELLED`；创建即 `PENDING`，
  `TaskScheduler` 调用 `Task.start()`；`Task.isTerminal()` 判断终态。
- `TaskStep` 是读模型里程碑：PREPARE/LOAD/EXECUTE/RETURN/CLOSED。
- 每个设备任务使用独立 `*TaskCreatedEvent`（如 `OpenMagazineTaskCreatedEvent`）；
  不存在通用 `DeviceActionTaskCreatedEvent`。

### Persistence / Read Model

- `task` / `process_instance` / 读模型表通过 MyBatis-Plus 持久化。
- Flyway migrations 在 `device-job-app/src/main/resources/db/migration`，当前到 `V47`。
  `V44` 已删除 `device.lock_owner_task_id`，`V45` 已删除 `magazine.slots`，
  `V46` 将列号迁移为 1 基，`V47` 增加 `task.request_id` 唯一索引。
- `TaskConverter` 负责 `TaskSpec` ↔ `TaskPO`；`TaskStatusViewListener` 等投影领域事件到 `*ViewPO`。
- `POST /api/devices/query/status` 与 `query/*` 用于首屏/降级；实时设备状态必须走 WebSocket。

### WebSocket

- `ws://<host>/ws/devices`，原生 WebSocket + JSON，无 STOMP/SockJS。
- `event` 驱动动画，`snapshot` 是完整 `DeviceVO`；前端不要用 `setInterval` 轮询设备状态。
- 报文带每设备 `seq`；客户端负责去重、缺口检测和 `resync` 快照校准。
- 服务端：`infrastructure/ws/`；wiring 在 `app/config/WebSocketConfig`。

## Commands

- **当前阶段：除非用户明确要求，不运行、不修改任何测试。**
- 构建（不跑测试）：`.\mvnw.cmd -pl device-job-app -am -DskipTests compile`
- 全量构建：`.\mvnw.cmd clean test`。`mvn` 不在 PATH，必须用 wrapper（Maven 3.9.9 / Java 17）。
- 单测：`.\mvnw.cmd -pl device-job-domain -am test "-Dtest=TaskTest"`；PowerShell 中给 `-D...` 加引号。
- 删除/重命名类后执行 `clean test-compile`，避免 `target/classes` 残留导致假编译通过。
- Dev run：先 `.\mvnw.cmd -pl device-job-app -am -DskipTests install`，再
  `.\mvnw.cmd -pl device-job-app spring-boot:run "-Dspring-boot.run.profiles=dev"`（8081）。
- Dev DB：`jdbc:mysql://127.0.0.1:3306/device-job`，`root`/`123456`；Flyway 启动自动迁移。
- 前端：`cd device-job-ui; npm install; npm run dev`（8848）。

## Gotchas

- **README 过期**：`README.md` / `README.en.md` 描述旧模块（`device-job-application`、`CommandDispatcher`、
  `ProcessStep`、`TaskReadSyncListener` 等）。以源码和本文件为准。
- `DefaultDeviceOperator` 是 stub，所有方法返回 `DeviceResult.ok()`；接真实硬件时替换。
- 手动设备 UseCase（`EjectTray`/`RotateDrum`/`OpenMagazine`/`Home*`/`Clear*Fault`）内部同步，
  硬件成功后才更新聚合/发事件；它们只由任务执行器调用，没有同步 HTTP 控制入口。
- `DiscMoveService` 直接执行移盘步骤，旋转实时判断，失败只做就地收尾；不要重新引入 LIFO 补偿。
- `MOVE` 不再使用 `process_instance`；历史 MOVE 行需要人工处理。
- 新增任务类型时必须同时补：`TaskType`、`TaskSpec`、`TaskFactory` 方法、`TaskCreationStrategy`、
  `TaskExecutor`、typed request DTO、`TaskController` 端点。
- 资源只能通过 ID 关联；TaskSpec 不持有其他聚合对象。
- 不要给 `CreateTaskCommand` 加 `taskId`，也不要在 Controller 生成任务 ID。
- `businessSource` 已移除，不要重新引入。
- 没有 CI/CD（无 `.github/`）；`device-job-api` 已不存在，DTO/PO/VO 在 `device-job-type`。
- OpenSpec：`openspec/changes/*`；skills 在 `.opencode/skills/openspec-*`。
