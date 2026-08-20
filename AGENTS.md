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
| `device-job-type` | Shared constants, enums (`TaskType`, `ProcessStep`, `ProcessStatus`), DTOs, POs, VOs |
| `device-job-domain` | Aggregates (`Task`, `Disc`, `Drive`, `Robot`, `Device`, `Magazine`), commands, events, ports |
| `device-job-application` | Process Manager orchestration, command handlers, ports |
| `device-job-infrastructure` | Adapters, repos, MyBatis mappers, `TaskReadSyncListener` (CQRS read model) |
| `device-job-trigger` | HTTP controllers (`TaskController`, `TaskGroupController`, `DeviceController`) |
| `device-job-app` | Spring Boot main + config (Redis, MyBatis-Plus, Guava EventBus, Flyway) |
| `device-job-admin` | Independent RuoYi admin system (Shiro, not part of DDD core) |

`device-job-ui` is a Vue/Vite frontend, not a Maven module.

## Architecture

```
Trigger → Application → Domain ← Infrastructure
                          ↓
                     Port interfaces
                          ↓
                 Adapters (infrastructure)
```

Single Guava `EventBus` (configured in `GuavaConfig`), registered subscribers:
- `TaskProcessManager` (application/process) — Process Manager, routes next command
- `TaskReadSyncListener` (infrastructure/listener) — CQRS read model sync to `TaskReadPO`
- `EventListener<? extends DomainEvent>` implementations (application/listener)

## Task Aggregate — Unified State Machine

`Task.java` supports 4 types via `taskType`:

| Type | Steps |
|------|-------|
| `BURN` | INIT → RES_ALLOC → MOVE_IN → BURN → MOVE_OUT |
| `MIGRATE` | INIT → RES_ALLOC → MOVE_IN → BURN → MIGRATE → MOVE_OUT |
| `CLEANUP` | INIT → RES_ALLOC → CLEAN |
| `COMPOSITE` | Merged from `ComposeTask`; has `deviceId` + multiple `driveIds`/`discIds` |

Step transitions are orchestrated by `TaskProcessManager` (application layer).
Physical device execution chain (no domain ports involved):

```
TaskProcessManager (Process Manager, application/process)
  → CommandDispatcher → CommandHandler (application/handler)
    → DeviceExecution (application/port)
      → DeviceExecutionAdapter (infrastructure/adapter)
        → DeviceOperator (infrastructure/device — owns hardware abstraction)
          → DefaultDeviceOperator (stub, returns ok())
```

Process Manager pattern (NOT Saga):
- `TaskProcessManager` maintains explicit `ProcessInstance` state per task (current step, resources, status) and routes the next command from (event + current step)
- Compensation is an **optional capability**: `CompensationRegistry` maps `ProcessStep` → `Compensation`; only steps that registered a compensation get one on failure (see `ProcessCompensationConfig` for the MOVING → release-disc example)

Key types:
- `ProcessStep` enum: WAITING_MOVE, MOVING, BURNING, CLEANING, RETURNING, FINISHED
- `ProcessStatus` enum: RUNNING, SUCCEEDED, FAILED, COMPENSATED
- `TaskStatus` enum: NEW, RUNNING, PAUSED, SUCCESS, FAILED, CANCELLED
- `Command` / `DomainEvent` — marker interfaces for commands and events

## Key workflows

1. **Process Manager** (`TaskProcessManager`): listens to domain events → updates `ProcessInstance` state → dispatches next command via `CommandDispatcher`; device calls happen in command handlers via `DeviceExecution`
2. **Compensation** (`CompensationRegistry`): optional per-step compensation actions executed on failure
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
- `device-job-api` module no longer exists; its DTO/PO/VO types moved to `device-job-type`
