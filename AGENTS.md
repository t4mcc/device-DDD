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
| `device-job-case` | Application layer (package `org.dxy.cases`): incoming-port `*UseCase` + impls, **Sagas**, **Policies**, command handlers, listeners, `AlarmService` |
| `device-job-infrastructure` | Adapters, repositories, MyBatis-Plus mappers/services, `*ViewListener` read-model projections, `ws/` WebSocket channel, device drivers |
| `device-job-trigger` | HTTP controllers: `TaskController`, `DeviceController`, `DeviceQueryController` |
| `device-job-app` | Spring Boot main + config (`GuavaConfig`, `WebSocketConfig`, `MybatisPlusConfig`, `JacksonConfig`, `CorsConfig`) + Flyway migrations |
| `device-job-admin` | Independent RuoYi admin (Shiro); not part of the DDD core |

`device-job-ui` is a Vue 3 / Vite frontend (Geeker-Admin based), not a Maven module.

## Architecture

Single Guava `EventBus`. `GuavaConfig` registers **every** `EventListener<? extends DomainEvent>` bean
after all singletons are ready (`SmartInitializingSingleton`) — to avoid the listener↔EventBus cycle.
Subscribers annotate methods with Guava `@Subscribe`. Aggregates are pure: you publish by
`aggregate.pullEvents()` then `eventBus.post(event)` (this "flush" pattern is repeated in Sagas/Policies/handlers).

```
Trigger → case (*UseCase impl) → Domain (aggregate) ⇒ DomainEvent ⇒ EventBus
                                                                    ├─ case: Saga / Policy / Listener
                                                                    └─ infrastructure: *ViewListener (read model)
```

Orchestration is **Saga + Policy**, NOT a Process Manager (see Gotchas):
- `case/saga/TaskDispatcher` subscribes to `*TaskCreatedEvent`, allocates disc/drive, then routes by
  `TaskType` to `BurnSaga` / `ScanSaga` / `MigrateSaga` / `MoveSaga` (all extend `AbstractTransferSaga`).
- `AbstractTransferSaga` is a non-linear event-driven flow: each `@Subscribe` handles one event and advances
  the step. The step lives in `case/saga/TransferStep` (application-layer enum, not a domain concept),
  carried in `SagaState`. `SagaStateStore` is write-through: in-memory cache + `saga_state` table
  (so a restart can recover). `MoveSaga` is plan-driven (`DiscMoveService` → `MovePlan` → `MoveStep`),
  records `inFlightStep` before each action, and advances only on the matching completion event.
- Policies: `CompensationPolicy` (failure/cancel/complete cleanup + `AlarmService`), `StateSyncPolicy`
  (keeps Disc/Drive/Magazine ledgers consistent — read-model projection cannot replace this),
  `HardwareFactPolicy` (hardware facts → `DeviceStateCommandHandler` commands),
  `ResourceDiscoveryPolicy` / `ExplicitResourcePolicy` (resource allocation).
- `DeviceStateCommandHandler` (case/handler) is the only command handler: applies device/resource state commands to aggregates.

Device execution chain (Saga/handler → hardware):

```
case → DeviceExecution (domain/port) → DeviceExecutionAdapter (infrastructure/adapter)
        → DeviceOperator (infrastructure/device) → DefaultDeviceOperator (stub)
```

## Task Model

`Task` (domain aggregate) is a thin VIP: `taskId`, `taskType`, `discId`, `driveId`, `deviceId`, `robotId`,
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

- `mvn compile` / `mvn test` — build all modules.
- Single test: `mvn -pl device-job-domain test -Dtest=TaskTest`.
- `mvn` may not be on `PATH`; use the Maven wrapper `.\mvnw.cmd` (works; Java 17 required).
- Dev run: `cd device-job-app; .\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev` (port 8081; `mvn` is not on
  `PATH` — use the wrapper `.\mvnw.cmd`, Maven 3.9.9, which downloads to `~/.m2/wrapper`).
  Dev DB `jdbc:mysql://127.0.0.1:3306/device-job` (`root`/`123456`); Flyway auto-migrates on startup.
- Frontend: `cd device-job-ui; npm install; npm run dev` (port 8848).

## Gotchas

- **Docs are stale**: `README.md` / `README.en.md` describe a Process Manager architecture
  (`device-job-application`, `TaskProcessManager`, `ProcessInstance`, `CommandDispatcher`, `CompensationRegistry`,
  `ProcessCompensationConfig`, `ProcessStep`/`ProcessStatus`, `TaskReadSyncListener`, `TaskReadPO`, `ComposeTask`).
  **None of these exist in code.** Trust the source and this file over the READMEs.
- `DefaultDeviceOperator` is a **stub** — every method returns `DeviceResult.ok()`. Replace with real hardware SDK/API calls.
- Manual device use cases (`EjectTray`/`RotateDrum`/`OpenMagazine`/`Home*`/`Clear*Fault` under `/api/devices/*`)
  are **synchronous** and convert the hardware outcome with `HardwareResults.ensure`, so state change + events
  happen only on hardware success (HTTP returns `R.code != 0` otherwise; UI must not animate). Saga-driven calls
  still ignore `DeviceResult`.
- `AbstractTransferSaga` still hard-codes `DEMO_DEVICE` / `DEMO_ROBOT` (id `1`); `MoveSaga` takes them from
  `Task`/`SagaState` (`CreateTaskUseCase` writes `device-job.device.id` / `device-job.robot.id`). Sagas
  resolve magazines by `(column, layer, slot)`; the domain carries only `CarryTarget`, and Z heights are resolved
  in infrastructure (`AxisResolver`).
  Saga state is persisted to `saga_state`; `MoveSagaRecovery` (on `ApplicationReadyEvent`) resumes MOVE at a
  step boundary, while a state with a non-null `inFlightStep` (crashed mid-action) is marked `MANUAL_REQUIRED`.
- Flyway migrations live in `device-job-app/src/main/resources/db/migration` (`V1`..`V29`), run with
  `out-of-order: true`, `validateOnMigrate: false`.
- No CI/CD config (no `.github/`). `device-job-api` no longer exists — its DTO/PO/VO types moved to `device-job-type`.
- Spec-driven changes live under `openspec/` (config `openspec/config.yaml`, `openspec/changes/*`); OpenSpec
  skills are in `.opencode/skills/openspec-*`.
