# Device-Job — Agent Guide

## Language

- 所有回复请使用中文
- 代码注释、变量命名等保持英文

## Project

Java 17 / Spring Boot 3.5 / Maven multi-module DDD + hexagonal architecture.
Industrial device task scheduler: event-driven, no polling.

## Modules

| Module | Role |
|--------|------|
| `device-job-type` | Shared constants, enums (`TaskType`, `TaskStep`), DTOs, type events |
| `device-job-domain` | Aggregates (`Task`, `Disc`, `Drive`, `Robot`), commands, events, ports |
| `device-job-application` | Service orchestration, sagas, command handlers, ports |
| `device-job-infrastructure` | Adapters, repos, MyBatis mappers |
| `device-job-trigger` | HTTP controllers, Guava EventBus listeners |
| `device-job-app` | Spring Boot main + config |
| `device-job-api` | API DTOs / POs / VOs |

## Architecture

```
Trigger → Application → Domain ← Infrastructure
                          ↓
                     Port interfaces
                          ↓
                 Adapters (infrastructure)
```

Two event buses coexist:
- **Spring `@EventListener`** — domain event orchestration (Saga, DeviceListener)
- **Guava `EventBus`** — device-layer async events (infrastructure ↔ device drivers)

## Task Aggregate — Unified State Machine

`Task.java` supports 4 types via `taskType`:

| Type | Steps |
|------|-------|
| `BURN` | INIT → RES_ALLOC → MOVE_IN → BURN → MOVE_OUT |
| `MIGRATE` | INIT → RES_ALLOC → MOVE_IN → BURN → MIGRATE → MOVE_OUT |
| `CLEANUP` | INIT → RES_ALLOC → CLEAN |
| `COMPOSITE` | Merged from `ComposeTask`; has `deviceId` + multiple `driveIds`/`discIds` |

Step transitions are controlled by `TaskFlowStrategy` (application layer).
Physical device execution chain (no domain ports involved):

```
BurnTaskSaga
  → DeviceExecution (application/port)
    → DeviceExecutionAdapter (infrastructure/adapter)
      → DeviceOperator (infrastructure/device — owns hardware abstraction)
        → DefaultDeviceOperator (stub, returns ok())
```

Key types:
- `TaskStep` enum (was `BurnTaskStep`): INIT, RESOURCES_ALLOCATED, MOVE_IN, BURN, MIGRATE, CLEAN, MOVE_OUT, DEVICE_CONFIG
- `TaskStatus` enum: INIT, READY, RUNNING, COMPLETED, FAILED
- `Command` / `DomainEvent` — marker interfaces for commands and events

## Key workflows

1. **Saga** (`BurnTaskSaga`): listens to domain events → dispatches next domain command via `CommandDispatcher` + calls device via `DeviceExecutionPort`
2. **Strategy** (`BurnTaskFlowStrategy`): maps (event, taskType) → next command
3. **DeviceListener**: receives domain events → loads Task → calls `task.handle(command)` → persists → publishes new events
4. `ComposeTask` and `FetchTask` are deprecated, merged into `Task`

## Commands

- `mvn compile` — compile all modules
- `mvn test -Dtest=ComposeTaskTest` — run specific test (note: `mvn` may not be in PATH; use full path or `mvn.cmd`)

## Gotchas

- `DefaultDeviceOperator` is a **stub** — all methods return `DeviceResult.ok()`. Replace with real hardware SDK/API calls
- `RobotArmControlImpl` / `DriveControlImpl` also return null (unused by the adapter but exist as domain port impls)
- `DiscMoveCommand` type used by `DiscMoveCommandListener` is **undefined** in accessible code
- `DeviceResult` is a simple POJO with `success`, `errorCode`, `message`
- No CI/CD config present (no `.github/` directory)
