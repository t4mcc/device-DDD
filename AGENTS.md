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

Single Guava `EventBus`. `GuavaConfig` registers **every** `EventListener<? extends DomainEvent>` bean
after all singletons are ready (`SmartInitializingSingleton`) — to avoid the listener↔EventBus cycle.
Subscribers annotate methods with Guava `@Subscribe`. Aggregates are pure: you publish by
`aggregate.pullEvents()` then `eventBus.post(event)` (this "flush" pattern is repeated in policies/handlers).

```
Trigger → case (*UseCase impl) → Domain (aggregate) ⇒ DomainEvent ⇒ EventBus
                                                                    ├─ case: ProcessManager / Policy / Listener
                                                                    └─ infrastructure: *ViewListener (read model)
```

Orchestration is **four independent Process Managers + terminal cleanup**:
- `case/process/move/MoveProcessManager` (MOVE), `burn/BurnProcessManager`,
  `scan/ScanProcessManager`, `migrate/MigrateProcessManager` share only the
  `ProcessManager` lifecycle base; each transfer flow owns its complete actions
  implementation (`BurnProcessActions` / `ScanProcessActions` / `MigrateProcessActions`).
- Each PM owns one definition, state enum and action enum; there is no shared
  `TransferProcessDefinition` and no `switch (taskType)` execution branch.
- Every PM persists `ProcessInstance` (`process_instance`) with its own
  `definitionKey` (`MOVE` / `BURN` / `SCAN` / `MIGRATE`), `inFlightAction`,
  cancellation/timeout/retry, and startup recovery (`ProcessRecovery`).
- PMs advance on **per-atomic-step events** (`DrumRotated`, `DiscPicked`,
  `DiscMoved`, `DiscPlaced`, ...). Public events are broadcast to all PMs, so each
  PM must ignore instances whose `definitionKey` is not its own.
- `TaskTerminationPolicy` only marks the task terminal and releases resources;
  there is **no reverse compensation** (no LIFO replay of completed actions).
- Failure/cancel go directly to `FAILED` / `CANCELLED`; `ProcessStatus` has no
  `COMPENSATING`. Unknown/in-flight results still become `MANUAL_REQUIRED`.
- `case/dispatch/TaskDispatcher` routes each `*TaskCreatedEvent` directly to the
  matching PM; `ProcessDefinitionRegistry` and the old `TaskProcessManager` are removed.
- `ProcessWatchdog` (`@Scheduled`) marks expired instances `MANUAL_REQUIRED`
  (`PROCESS_TIMEOUT`); `ProcessQueryController` (`/api/process/query*`) exposes
  read-only process state.
- Policies: `TaskTerminationPolicy` (terminal cleanup + `AlarmService`), `StateSyncPolicy`
  (keeps Disc/Drive/Magazine ledgers consistent — read-model projection cannot replace this),
  `HardwareFactPolicy` (hardware facts → `DeviceStateCommandHandler` commands),
  `ResourceDiscoveryPolicy` / `ExplicitResourcePolicy` (resource allocation).
- `DeviceStateCommandHandler` (case/handler) is the only command handler: applies device/resource state commands to aggregates.
- Domain move: `DiscMovePlanner` plans `MovePlan`; `DiscMoveService` (interface) exposes only `move(discId, from, to)`; `DiscMoveServiceImpl` (`org.dxy.domain.service.impl`) resolves aggregates/plans, executes through `DeviceExecution`, updates aggregates and returns events. It does not save aggregates/EventBus/transactions. The existing PMs do not call it yet.

Device execution chain (ProcessManager/handler → hardware):

```
case → DeviceExecution (domain/port) → DeviceExecutionAdapter (infrastructure/adapter)
        → DeviceOperator (infrastructure/device) → DefaultDeviceOperator (stub)
```

## Task Model

`Task` (domain aggregate) is a thin VIP: `taskId`, `taskType`, `discId`, `driveId`, `deviceId`,
`targetLocation`, `status`, `errorCode`, `errorReason`. There is **no per-step state machine inside `Task`**.

- `TaskType` (`device-job-type/constant`): `BURN`, `SCAN`, `MIGRATE`, `MOVE`.
- `TaskStatus`: `RUNNING`, `SUCCESS`, `FAILED`, `CANCELLED`.
- `TaskStep` (read-model milestone): `PREPARE`, `LOAD`, `EXECUTE`, `RETURN`, `CLOSED` — distinct from `TransferStep`.
- Creational factories: `Task.createBurn/createScan/createMigrate/createMove` (each emits its `*TaskCreatedEvent`).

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
  The current PMs live in `case/process/{move,burn,scan,migrate}`.
- **Current branch is post-rollback (`v2`)**: four PMs call their own action classes,
  which invoke `DeviceExecution` directly. There is no `DeviceAtomicPort`,
  `DiscMoveFlow`, `MoveRequestedEvent`, or L0/L1/L2 move-flow split.
  `openspec/changes/complete-layered-move-flows/` and
  `openspec/changes/clarify-capability-execution-granularity/` are empty leftover directories after
  the rollback; do not implement from them or assume those classes exist.
- `DefaultDeviceOperator` is a **stub** — every method returns `DeviceResult.ok()`. Replace with real hardware SDK/API calls.
- Manual device use cases (`EjectTray`/`RotateDrum`/`OpenMagazine`/`Home*`/`Clear*Fault` under `/api/devices/*`)
  are **synchronous** and convert the hardware outcome with `HardwareResults.ensure`, so state change + events
  happen only on hardware success (HTTP returns `R.code != 0` otherwise; UI must not animate). PM-driven calls
  still ignore `DeviceResult`.
- `MoveProcessDefinition` / `BurnProcessDefinition` / `ScanProcessDefinition` /
  `MigrateProcessDefinition` take device/disc/drive from `ProcessStartContext` /
  `process_instance`; no hard-coded demo ids. Magazines are resolved by `(column, layer, slot)`; the domain
  carries only `CarryTarget`, and Z heights are resolved in infrastructure (`AxisResolver`).
  PM state is persisted to `process_instance` (including `lastProgressAt`/`deadline`/`maxRetries`/`cancelRequested`);
  `ProcessRecovery` resumes at a state boundary, while a non-null `inFlightAction` (crashed mid-action) is marked
  `MANUAL_REQUIRED`. `ProcessWatchdog` marks expired instances `MANUAL_REQUIRED` (`PROCESS_TIMEOUT`).
- **No automatic recovery on failure**: confirmed failures leave the physical state where it stopped
  (e.g. robot carrying a disc, magazine open); the task is `FAILED`, the lock is released, and the
  drive/disc is flagged for manual handling. Do not reintroduce LIFO compensation without a new spec.
- Flyway migrations live in `device-job-app/src/main/resources/db/migration` (`V1`..`V38`), run with
  `out-of-order: true`, `validateOnMigrate: false`.
- No CI/CD config (no `.github/`). `device-job-api` no longer exists — its DTO/PO/VO types moved to `device-job-type`.
- Spec-driven changes live under `openspec/` (config `openspec/config.yaml`, `openspec/changes/*`); OpenSpec
  skills are in `.opencode/skills/openspec-*`.
