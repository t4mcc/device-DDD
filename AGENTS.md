# Device-Job — Agent Guide

## Language

- 所有回复请使用中文
- 代码注释使用中文；类名/方法名/变量名保持英文

## Project

Java 17 / Spring Boot 3.5 / Maven multi-module DDD + hexagonal architecture.
Industrial optical-disc task scheduler: event-driven, no polling. Package root `org.dxy`.

## Modules

| Module | Role |
|--------|------|
| `device-job-type` | Shared constants/enums, DTOs, POs (`*PO`), VOs, `R`, `DeviceResult` |
| `device-job-domain` | Aggregates (`Task`, `Disc`, `Drive`, `Magazine`, `Device`) + child entities (`Drum`, `RobotArm`), commands, events, port interfaces |
| `device-job-case` | Application layer (package `org.dxy.cases`): incoming-port `*UseCase` + impls, **Process Manager**, **Policies**, command handlers, listeners, `AlarmService` |
| `device-job-infrastructure` | Adapters, repositories, MyBatis-Plus mappers/services, `*ViewListener` read-model projections, `ws/` WebSocket channel, device drivers |
| `device-job-trigger` | HTTP controllers: `TaskController`, `DeviceController`, `DeviceQueryController` |
| `device-job-app` | Spring Boot main + config (`GuavaConfig`, `WebSocketConfig`, `MybatisPlusConfig`, `JacksonConfig`, `CorsConfig`) + Flyway migrations |
| `device-job-admin` | Independent RuoYi admin (Shiro); not part of the DDD core |

`device-job-ui` is a Vue 3 / Vite frontend (Geeker-Admin based), not a Maven module.

## Architecture

### 执行粒度原则

1. **单聚合原子动作 → 调聚合方法（+ 端口发指令）**
   - 例：弹出盘匣、关闭光驱、机械手取盘。
   - 由用例/actions 负责“先端口成功，再聚合方法”，不为单个原子动作新增领域服务。
2. **跨聚合有编排规则 → 领域服务**
   - 例：移盘、还盘、刻录。
   - 领域服务可以依赖领域端口（如 `DeviceExecution`），但不访问仓储、不发布事件、不管理事务。
3. **多领域服务按用例串联 → 应用层用例/Process Manager 编排**
   - 例：刻录流程 = 移盘 → 刻录 → 还盘。
   - 应用层负责加载聚合、事务边界、权限、追踪、幂等键、事件发布和终态收敛。

Single Guava `EventBus`. `GuavaConfig` registers **every** `EventListener<? extends DomainEvent>` bean
after all singletons are ready (`SmartInitializingSingleton`) — to avoid the listener↔EventBus cycle.
Subscribers annotate methods with Guava `@Subscribe`. Aggregates are pure: you publish by
`aggregate.pullEvents()` then `eventBus.post(event)` (this "flush" pattern is repeated in policies/handlers).

```
Trigger → case (*UseCase impl) → Domain (aggregate) ⇒ DomainEvent ⇒ EventBus
                                                                    ├─ case: ProcessManager / Policy / Listener
                                                                    └─ infrastructure: *ViewListener (read model)
```

Orchestration is **one task scheduler + per-type executors + terminal cleanup**:
- `case/dispatch/TaskScheduler` is the only scheduling entry. It subscribes to every
  `*TaskCreatedEvent` and terminal event, selects the next `PENDING` task per
  `deviceId`, marks it `RUNNING`, and dispatches through `TaskExecutorRegistry`.
- Every `TaskType` uses the same `TaskExecutor` contract. `TaskExecutorRegistry` maps
  `TaskType` to one executor; there is no "single-step task" vs "process task" branch.
- `MoveTaskExecutor` delegates to `MoveTaskHandler`, which calls `DiscMoveService`; MOVE has no `process_instance`.
- `BurnTaskExecutor` / `ScanTaskExecutor` / `MigrateTaskExecutor` wrap the existing
  `BurnProcessManager` / `ScanProcessManager` / `MigrateProcessManager`. PMs remain internal
  step engines, not task categories or scheduling entries.
- `TaskDispatcher` no longer exists.
- Transfer PMs persist `ProcessInstance` (`process_instance`) with their own
  `definitionKey` (`BURN` / `SCAN` / `MIGRATE`), `inFlightAction`,
  cancellation/timeout/retry, and startup recovery (`ProcessRecovery`).
- PMs advance on **per-atomic-step events** (`DrumRotated`, `DiscPicked`,
  `DiscMoved`, `DiscPlaced`, ...). Public events are broadcast to all PMs, so each
  PM must ignore instances whose `definitionKey` is not its own.
- `TaskTerminationPolicy` only marks the task terminal and releases resources;
  there is **no reverse compensation** (no LIFO replay of completed actions).
- Failure/cancel go directly to `FAILED` / `CANCELLED`; `ProcessStatus` has no
  `COMPENSATING`. Unknown/in-flight results still become `MANUAL_REQUIRED`.
- `TaskScheduler` also re-queues `PENDING` tasks on startup; `ProcessRecovery` resumes
  running PM instances.
- `ProcessWatchdog` (`@Scheduled`) marks expired instances `MANUAL_REQUIRED`
  (`PROCESS_TIMEOUT`); `ProcessQueryController` (`/api/process/query*`) exposes
  read-only process state.
- Policies: `TaskTerminationPolicy` (terminal cleanup + `AlarmService`), `StateSyncPolicy`
  (keeps Disc/Drive/Magazine ledgers consistent for transfer actions/manual use cases — read-model
  projection cannot replace this), `HardwareFactPolicy` (hardware facts → `DeviceStateCommandHandler` commands),
  `ResourceDiscoveryPolicy` / `ExplicitResourcePolicy` (resource allocation).
- `DeviceStateCommandHandler` (case/handler) is the only command handler: applies device/resource state commands to aggregates.
- Domain move: `DiscMoveService` (interface) exposes only `move(DiscMoveContext)` where the sealed context is `SlotToDrive` / `SlotToSlot` / `DriveToSlot`; `DiscMoveServiceImpl` (`org.dxy.domain.service.impl`) switches on the direction, executes steps directly, checks rotation at execution time and does best-effort inline compensation. It uses `DeviceExecution`, updates aggregates and returns events; the application layer loads aggregates and builds the context. It does not access Repository/EventBus/transactions. MOVE uses it directly via `MoveTaskHandler`; transfer PMs do not call it yet.
- Device action executors (`OpenMagazineTaskExecutor`, `CloseMagazineTaskExecutor`,
  `PickDiscTaskExecutor`, `PlaceDiscTaskExecutor`, `EjectTrayTaskExecutor`,
  `RetractTrayTaskExecutor`, `RotateDrumTaskExecutor`, `HomeDrumTaskExecutor`,
  `MoveRobotArmTaskExecutor`, `HomeRobotArmTaskExecutor`, `ClearRobotFaultTaskExecutor`,
  `ClearDriveFaultTaskExecutor`) all implement `TaskExecutor`. `DeviceController` only exposes
  register/activate; device control is task-based.

Device execution chain (ProcessManager/handler → hardware):

```
case → DeviceExecution (domain/port) → DeviceExecutionAdapter (infrastructure/adapter)
        → DeviceOperator (infrastructure/device) → DefaultDeviceOperator (stub)
```

## Task Model

`Task` (domain aggregate) is a thin VIP: `taskId`, `spec`, `deviceId`, `status`, `errorCode`, `errorReason`.
`spec` is a sealed `TaskSpec` (`BurnSpec` / `ScanSpec` / `MigrateSpec` / `MoveSpec` / device-action specs) and owns all type-specific resources. There is **no per-step state machine inside `Task`** and no flat `discId`/`driveId`/`magazineId`/`targetLocation` fields.

- `TaskType` (`device-job-type/constant`): `BURN`, `SCAN`, `MIGRATE`, `MOVE`, `OPEN_MAGAZINE`, `CLOSE_MAGAZINE`, `PICK_DISC`, `PLACE_DISC`, `EJECT_TRAY`, `RETRACT_TRAY`, `ROTATE_DRUM`, `HOME_DRUM`, `MOVE_ROBOT_ARM`, `HOME_ROBOT_ARM`, `CLEAR_ROBOT_FAULT`, `CLEAR_DRIVE_FAULT`. `TaskController` exposes one typed endpoint per type.
- `TaskStatus`: `PENDING`, `RUNNING`, `SUCCESS`, `FAILED`, `CANCELLED`; creation is `PENDING`, `TaskScheduler` calls `Task.start()` before executing.
- `TaskStep` (read-model milestone): `PREPARE`, `LOAD`, `EXECUTE`, `RETURN`, `CLOSED` — distinct from `TransferStep`.
- Creational factory: `TaskFactory` exposes one method per `TaskType` and emits the corresponding `*TaskCreatedEvent`; `Task` has no static creation methods. `CreateTaskUseCase.create(CreateTaskCommand)` is the single creation entry and selects a `TaskCreationStrategy` via `TaskCreationStrategyRegistry`.

## Read Model (CQRS)

`infrastructure/listener/*ViewListener` (e.g. `TaskStatusViewListener`, `DriveLedgerViewListener`,
`DiscLocationViewListener`, `AlarmViewListener`) project events into `*ViewPO` tables via MyBatis-Plus mappers
(`*ViewMapper`), upserting by business key. Query side: `DeviceQueryController` + `dao/service/*ViewService`.

## Real-time device channel (WebSocket)

- Device motion is **pushed, never polled**: frontend must not use `setInterval` for device state.
  `three-drum` subscribes `ws://<host>/ws/devices` (native WebSocket + JSON, no STOMP/SockJS).
- Server side: `infrastructure/ws/` — `DeviceWebSocketHandler`, `DeviceSubscriptionRegistry`
  (sessions + per-device isolation + heartbeat), `DeviceEventStreamPublisher` (EventBus → `event` messages
  + 150 ms coalesced `snapshot`), `DeviceEventMapper`, `DeviceIdResolver`; wiring in `app/config/WebSocketConfig`.
- Messages: `event` (per-event, drives animation) and `snapshot` (full `DeviceStatusVO`, same shape as
  `POST /api/devices/query/status`). Longs are serialized as strings by `JacksonConfig`.
- `query/*` HTTP endpoints stay as initial-load / fallback when the channel is down.

## Commands

- From repo root: `.\mvnw.cmd clean test` — build/test all modules. `mvn` is **not** on `PATH`;
  always use the wrapper (`Maven 3.9.9`, Java 17 required).
- Single test: `.\mvnw.cmd -pl device-job-domain -am test "-Dtest=TaskTest"`.
  Quote `-D...` arguments in PowerShell; add `-am` when dependent modules changed.
- After deleting/renaming classes, run `clean test-compile`: incremental compilation can retain
  stale `target/classes` and hide broken references.
- Dev run: first `.\mvnw.cmd -pl device-job-app -am -DskipTests install`, then
  `.\mvnw.cmd -pl device-job-app spring-boot:run "-Dspring-boot.run.profiles=dev"`
  (port 8081; wrapper is at repo root, not inside `device-job-app`). Dev DB
  `jdbc:mysql://127.0.0.1:3306/device-job` (`root`/`123456`); Flyway auto-migrates on startup.
- Frontend: `cd device-job-ui; npm install; npm run dev` (port 8848).

## Gotchas

- **Docs are stale**: `README.md` / `README.en.md` describe an older layout
  (`device-job-application`, `CommandDispatcher`, `ProcessCompensationConfig`, `ProcessStep`,
  `TaskReadSyncListener`, `TaskReadPO`, `ComposeTask`). Trust the source and this file.
  The current transfer PMs live in `case/process/{burn,scan,migrate}`; MOVE uses
  `case/process/move/MoveTaskHandler`.
- **Current branch is post-rollback (`v2`)**: three transfer PMs call their own action classes,
  which invoke `DeviceExecution` directly; MOVE calls `DiscMoveService` directly and has no PM.
  There is no `DeviceAtomicPort`, `DiscMoveFlow`, `MoveRequestedEvent`, or L0/L1/L2 move-flow split.
  `openspec/changes/complete-layered-move-flows/` and
  `openspec/changes/clarify-capability-execution-granularity/` are empty leftover directories after
  the rollback; do not implement from them or assume those classes exist.
- `DefaultDeviceOperator` is a **stub** — every method returns `DeviceResult.ok()`. Replace with real hardware SDK/API calls.
- Manual device use cases (`EjectTray`/`RotateDrum`/`OpenMagazine`/`Home*`/`Clear*Fault`) are
  **synchronous internally** and convert the hardware outcome with `HardwareResults.ensure`, so state
  change + events happen only on hardware success. They are now invoked by task executors, not by
  `/api/devices/*` control endpoints. Transfer PM actions still ignore `DeviceResult`; `DiscMoveService` does not.
- `BurnProcessDefinition` / `ScanProcessDefinition` / `MigrateProcessDefinition` take
  device/disc/drive from `ProcessStartContext` / `process_instance`; no hard-coded demo ids.
  Magazines are resolved by `(column, layer, slot)`; the domain
  carries only `CarryTarget`, and Z heights are resolved in infrastructure (`AxisResolver`).
  PM state is persisted to `process_instance` (including `lastProgressAt`/`deadline`/`maxRetries`/`cancelRequested`);
  `ProcessRecovery` resumes at a state boundary, while a non-null `inFlightAction` (crashed mid-action) is marked
  `MANUAL_REQUIRED`. `ProcessWatchdog` marks expired instances `MANUAL_REQUIRED` (`PROCESS_TIMEOUT`).
  Existing `MOVE` rows in `process_instance` are no longer resumed and require manual handling.
- **No automatic recovery on failure**: confirmed failures leave the physical state where it stopped
  (e.g. robot carrying a disc, magazine open); the task is `FAILED`, the lock is released, and the
  drive/disc is flagged for manual handling. Do not reintroduce LIFO compensation without a new spec.
- Flyway migrations live in `device-job-app/src/main/resources/db/migration` (`V1`..`V38`), run with
  `out-of-order: true`, `validateOnMigrate: false`.
- No CI/CD config (no `.github/`). `device-job-api` no longer exists — its DTO/PO/VO types moved to `device-job-type`.
- Spec-driven changes live under `openspec/` (config `openspec/config.yaml`, `openspec/changes/*`); OpenSpec
  skills are in `.opencode/skills/openspec-*`.
