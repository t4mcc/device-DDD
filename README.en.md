# ⚙️ Device-Job — Industrial Device Task Scheduling Engine

> An **event-driven** industrial device task scheduling engine built on **DDD + Hexagonal Architecture + CQRS**.

---

## 📦 Overview

Device-Job is designed for optical disc burning production lines. It uses **Domain-Driven Design** to abstract device tasks into aggregates, commands, and events, while **CQRS** separates the command side (strict business logic) from the query side (flexible display).

| Dimension | Choice |
|-----------|--------|
| Language | Java 17 |
| Framework | Spring Boot 3.5 |
| Architecture | DDD + Hexagonal |
| Pattern | CQRS (Command/Query Separation) |
| Events | Guava EventBus (infrastructure) + Spring `@EventListener` (domain orchestration) |
| Persistence | MyBatis-Plus + Flyway |
| Frontend | Vue 3 + Element Plus + TypeScript |

---

## 🧱 DDD Layered Architecture

```
┌─────────────────────────────────────────────────────────┐
│                   device-job-trigger                      │
│   HTTP Controllers · Guava EventBus Listeners · Callbacks │
├─────────────────────────────────────────────────────────┤
│                  device-job-application                    │
│   Process Manager · Command Dispatch · Application Ports   │
├─────────────────────────────────────────────────────────┤
│                     device-job-domain                      │
│   Aggregates(Task/Disc/Drive/Robot) · Commands · Events   │
├─────────────────────────────────────────────────────────┤
│                device-job-infrastructure                   │
│   Adapters(Repository/Device) · MyBatis · Device Drivers  │
├─────────────────────────────────────────────────────────┤
│              device-job-type (Shared Constants/DTO/PO)    │
└─────────────────────────────────────────────────────────┘
```

### Module Responsibilities

| Module | Role |
|--------|------|
| `device-job-type` | Shared constants (`TaskType`/`ProcessStep`/`ProcessStatus`), DTOs, POs, device events |
| `device-job-domain` | Domain core: aggregates (`Task`), commands (`*Command`), domain events (`*Event`), port definitions |
| `device-job-application` | Application orchestration: Process Manager (`TaskProcessManager`), command handlers (`CommandDispatcher`), compensation registry (`CompensationRegistry`) |
| `device-job-infrastructure` | Adapter implementations: Repositories, `DeviceExecutionAdapter`, `TaskReadSyncListener`, `DeviceOperator` |
| `device-job-trigger` | Entry points: HTTP Controllers (`TaskGroupController`/`TaskController`), Guava listeners |
| `device-job-app` | Spring Boot main class + Guava EventBus configuration |

### Dependency Direction

```
Trigger → Application → Domain ← Infrastructure
                          ↓
                     Port Interfaces
                          ↓
                    Adapter Implementations
```

---

## 🎯 CQRS Pattern

The system fully separates the **command side (write)** from the **query side (read)**:

### Command Side — `task` table

- **Aggregate Root** `Task` encapsulates the full business state machine, validating every step transition
- Receives `*Command` → validates state → changes aggregate state → publishes `*Event`
- Events drive the Process Manager for next-step orchestration
- Uses **Guava EventBus** to pass events between domain and application layers

**Typical command flow:**
```
TaskCreatedCommand → Task.handle() → TaskCreatedEvent
                                                ↓
                        TaskProcessManager listens to event
                                                ↓
                          ResourcesAllocatedCommand → Task.handle() → ...
```

### Query Side — `task_read` table

- Independent **read model**, synchronized via `TaskReadSyncListener` subscribing to domain events in real time
- Tree structure with `level` field: `level=1` task group, `level=2` sub-task
- Parent-child relationship via `parentId`; frontend loads children lazily on expand

**Sync flow:**
```
TaskCreatedEvent → TaskReadSyncListener → INSERT task_read (level=1 group + level=2 sub-tasks)
ResourcesAllocatedEvent → TaskReadSyncListener → UPDATE disc_id / drive_id
BurnSucceededEvent → TaskReadSyncListener → UPDATE sub-task status
```

---

## 🔄 Task Types & State Machine

### Three Task Types

| Type | Description | Step Chain |
|------|-------------|------------|
| `BURN` | Standard burn | `INIT → RES_ALLOC → MOVE_IN → BURN → MOVE_OUT` |
| `MIGRATE` | Migrate burn | `INIT → RES_ALLOC → MOVE_IN → BURN → MIGRATE → MOVE_OUT` |
| `CLEANUP` | Cleanup | `INIT → RES_ALLOC → CLEAN` |

### Core Steps

| Step | Meaning | Business Action |
|------|---------|-----------------|
| `INIT` | Initial | Task created, waiting for resource allocation |
| `RES_ALLOC` | Resource Allocation | Assign disc and drive |
| `MOVE_IN` | **Disc Move In** | Robot arm moves disc from magazine to drive |
| `BURN` | **Burn** | Drive executes burning operation |
| `MIGRATE` | **Migrate** | (MIGRATE only) Data migration |
| `MOVE_OUT` | **Disc Return** | Robot arm returns disc from drive to magazine |
| `CLEAN` | Clean | Clean drive/device |

### Task Status

| Status | Meaning |
|--------|---------|
| `INIT` | Task created |
| `READY` | Resources allocated, ready to execute |
| `RUNNING` | Currently executing |
| `COMPLETED` | All steps completed |
| `FAILED` | Step failed, task terminated |

---

## 🧭 Process Manager Orchestration Layer

`TaskProcessManager` is the **process orchestration hub** for the entire task workflow, located in the application layer (`device-job-application`). It subscribes to all domain events via Guava EventBus `@Subscribe` and drives the task forward step by step.

> **Why Process Manager instead of Saga?**
> Device operations like Burn/Scan/Migration are essentially **process orchestration**, not a long-running
> transaction consistency protocol. A Process Manager explicitly maintains a `ProcessInstance` per task
> (current step, allocated resources, status) and routes the next command from (event + current step);
> compensation is an **optional capability** registered on specific steps, rather than a default
> compensating chain defined for the whole flow like in Saga.

### Process Manager Responsibilities

| Capability | Description |
|------------|-------------|
| **Process Instance** | `ProcessInstance` tracks taskId/taskType/current step/resources/status |
| **Event Listening** | Subscribes to domain events covering the full task lifecycle |
| **Command Dispatch** | Sends the next command back to the domain layer via `CommandDispatcher` |
| **Step Routing** | Advances `ProcessStep` (WAITING_MOVE → MOVING → BURNING → RETURNING → FINISHED) from event + current step |
| **Device Invocation** | Device calls happen in command handlers via `DeviceExecution` port |
| **Optional Compensation** | `CompensationRegistry` maps `ProcessStep` → `Compensation`; only registered steps get compensated on failure |

### Orchestration Example — BURN Type

```
TaskProcessManager listens → Dispatches command        → Next event
─────────────────────────────────────────────────────────────────
TaskCreatedEvent        → ResourcesAllocatedCommand   → ResourcesAllocatedEvent
ResourcesAllocatedEvent → TaskStartedCommand + MoveDiscCommand
  (ProcessInstance.assignResources, step → MOVING)
DriveLoadedEvent        → BurnDiscCommand             → DriveCompletedEvent
  (step → BURNING)
DriveCompletedEvent     → ReturnDiscCommand           → DiscReturnedToSlotEvent
  (step → RETURNING)
DiscReturnedToSlotEvent → TaskCompletedCommand        → Task completed
  (step → FINISHED, ProcessInstance.complete())
```

### Compensation (Optional Capability)

```java
// Only the MOVING step registers a compensation: release the allocated disc on move failure
registry.register(ProcessStep.MOVING, instance -> {
    Disc disc = discRepository.getById(instance.getDiscId());
    disc.release();
    discRepository.update(disc);
});
```

Steps without a registered compensation only mark the flow as failed on error — this is exactly what
"compensation is an optional capability" means, not a default Saga semantic.

---

## 🗄️ Flyway Database Migration

The project uses **Flyway** for automatic database version management. On startup, Flyway detects and executes all pending migration scripts — no manual SQL needed.

### Configuration

```yaml
# application-dev.yml
spring:
  flyway:
    enabled: true               # Enable Flyway
    baseline-on-migrate: true   # Allow baseline on non-empty databases
    clean-disabled: true        # Prevent accidental data deletion
    locations: classpath:db/migration
    table: flyway_schema_history
```

### Migration Scripts

`device-job-app/src/main/resources/db/migration/`

| Version | File | Content |
|---------|------|---------|
| V1 | `V1__device.sql` | Create device table |
| V2 | `V2__disc.sql` | Create disc table |
| V3 | `V3__drive.sql` | Create drive table |
| V4 | `V4__magazine.sql` | Create magazine table |
| V5 | `V5__task.sql` | Create task table (command model) |
| V6 | `V6__domain_event.sql` | Create domain event table |
| V7 | `V7__task_read.sql` | Create read model table (CQRS query side) |

Flyway executes scripts in version order on startup. The `flyway_schema_history` table records execution history. Seed data can be added directly as INSERT statements in any version script.

---

## ⚡ Core Flow Details

### Burn Flow (BURN)

```
User creates task
     │
     ▼
TaskCreatedEvent ──→ TaskReadSyncListener ──→ INSERT task_read (group + sub-tasks)
     │
     ▼
TaskProcessManager ──→ ResourcesAllocatedCommand
     │
     ▼
ResourcesAllocatedEvent ──→ TaskReadSyncListener ──→ UPDATE disc_id/drive_id
     │
     ▼
TaskProcessManager ──→ TaskStartedCommand + MoveDiscCommand (ProcessInstance.assignResources)
     │
     ▼
MoveDiscCommandHandler ──→ DeviceExecution.moveDisc()
     │                                      │
     │                                      ▼
     │                              DeviceOperator.placeDisc() → DeviceResult
     │                                      │
     │                                      ▼
     │                              Drive.confirmLoaded() → DriveLoadedEvent
     │                                      │
     ▼                                      ▼
TaskProcessManager ◄── DriveLoadedEvent (step → BURNING)
     │
     └──→ BurnDiscCommand
                                         │
                                         ▼
                                       ... (burn → disc return → complete)
```

### Full Event Chain Reference

```
User trigger → TaskCreatedEvent
  → ProcessManager: create ProcessInstance → allocate resources → ResourcesAllocatedEvent
    → SyncListener: write discId/driveId
    → ProcessManager: next = TaskStarted + MoveDisc
  → Handler: notify device to move disc → DeviceExecution.moveDisc()
    → Adapter: deviceOperator.placeDisc()
    → Aggregate event: DriveLoadedEvent (step → BURNING)
  → ProcessManager: move done → next = BurnDiscCommand
  → Handler: notify device to burn → DeviceExecution.burn()
    → Adapter: deviceOperator.startBurn()
    → Aggregate event: DriveCompletedEvent (step → RETURNING)
  → ProcessManager: burn done → next = ReturnDiscCommand
  → Handler: notify device to return disc → DeviceExecution.returnDisc()
    → Adapter: deviceOperator.returnDisc()
    → Aggregate event: DiscReturnedToSlotEvent (step → FINISHED, flow complete)
  → ProcessManager: return done → TaskCompletedCommand
    → SyncListener: update MOVE_OUT status + group status = COMPLETED
```

### Event Bus Model

Two event buses work together:

```
┌────────────────────────────────────────────────────┐
│                  Domain Event Bus                    │
│              (Guava EventBus)                       │
│                                                      │
│  TaskCreatedEvent → [TaskProcessManager,             │
│                      TaskReadSyncListener]           │
│  ResourcesAllocatedEvent → [same]                    │
│  DriveLoadedEvent → [same]                           │
│  DriveCompletedEvent → [same]                        │
│  ...                                                 │
└────────────────────────────────────────────────────┘
                   ↕ event-driven
┌────────────────────────────────────────────────────┐
│                  Device Event Bus                    │
│              (Guava EventBus)                       │
│                                                      │
│  DiscMoveCompleted → DiscMoveCommandListener        │
│  BurnCompleted → [corresponding listener]            │
│  DiscReturnCompleted → [corresponding listener]      │
└────────────────────────────────────────────────────┘
```

---

## 🗄️ CQRS Read Model — Tree Display

### Table Structure `task_read`

```sql
task_read (
  id            BIGINT        -- Node ID
  task_group_id BIGINT        -- Task group ID, shared within group
  parent_id     BIGINT        -- Parent node ID, NULL for root
  task_name     VARCHAR(256)  -- Node name
  task_type     VARCHAR(50)   -- Task type
  step_code     VARCHAR(50)   -- Step code
  status        VARCHAR(20)   -- Status
  error_message VARCHAR(500)  -- Error message
  device_id     BIGINT        -- Device ID
  disc_id       BIGINT        -- Disc ID
  drive_id      BIGINT        -- Drive ID
  level         TINYINT       -- Level: 1=task group, 2=sub-task
  sort_order    INT           -- Sort order
)
```

### Frontend Display

```
┌─ Task Group (level=1) ──────────────────────────────┐
│ Group ID │ Type │ Status │ Device │ Created │ Expand ▶│
├────────────────────────────────────────────────────┤
│ Expanded sub-tasks (level=2):                        │
│ ┌─ Sub-table ────────────────────────────────────┐ │
│ │ Sub-task(MOVE_IN) │ Status │ DiscID │ DriveID │ │ │
│ │ Sub-task(BURN)    │ Status │ DiscID │ DriveID │ │ │
│ │ Sub-task(RETURN)  │ Status │ DiscID │ DriveID │ │ │
│ └─────────────────────────────────────────────────┘ │
└────────────────────────────────────────────────────┘
```

- Root node list queries only `level=1` data
- Expanding a row loads children dynamically by `parentId`
- Supports filtering by status (INIT/READY/RUNNING/COMPLETED/FAILED) and type (BURN/MIGRATE/CLEANUP)

---

## 🧩 Key Source Files

| Area | File |
|------|------|
| Task Aggregate State Machine | `device-job-domain/.../aggregate/Task.java` |
| Domain Event Definitions | `device-job-domain/.../event/task/*.java`, `event/drive/*.java`, `event/disc/*.java` |
| Command Definitions | `device-job-domain/.../command/burn/*.java`, `command/task/*.java` |
| Process Manager Orchestration | `device-job-application/.../process/TaskProcessManager.java` |
| Process Instance State | `device-job-application/.../process/ProcessInstance.java` |
| Compensation Capability | `device-job-application/.../process/CompensationRegistry.java` + `ProcessCompensationConfig.java` |
| CQRS Read Model Sync | `device-job-infrastructure/.../listener/TaskReadSyncListener.java` |
| Device Execution Adapter | `device-job-infrastructure/.../adapter/DeviceExecutionAdapter.java` |
| Device Driver Abstraction | `device-job-infrastructure/.../device/DeviceOperator.java` |
| Read Model REST API | `device-job-trigger/.../http/TaskGroupController.java` |
| EventBus Configuration | `device-job-app/.../config/GuavaConfig.java` |
| Frontend Task Page | `device-job-ui/src/views/task/index.vue` |
| Frontend API Definitions | `device-job-ui/src/api/modules/system.ts` |

---

## 🔧 Quick Start

```bash
# 1. Create database
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS device_job DEFAULT CHARSET utf8mb4;"

# 2. Start backend — Flyway creates tables automatically
cd device-job-app
mvn spring-boot:run -Dspring-boot.run.profiles=dev

# 3. Start frontend
cd device-job-ui
npm install
npm run dev

# 4. Open http://localhost:8848
```

### Environment

- Backend port: `8081`
- Frontend port: `8848`
- Frontend proxy: `/api/device` → `localhost:8081`, `/api/admin` → `localhost:80`
- Database: `device_job`, user `root`, password `123456`

---

## 📐 Architecture Principles

1. **Domain layer has zero dependencies** — no framework or infrastructure dependencies
2. **Ports & Adapters** — all external dependencies are inverted via port interfaces
3. **Event-driven** — aggregate state changes notify downstream via events, never direct calls
4. **CQRS read/write separation** — commands go through `Task` aggregate + `task` table, queries go through `task_read` read model
5. **Process Manager orchestration** — cross-step flows are orchestrated by `TaskProcessManager` with explicit process instance state; compensation is an optional capability registered per step, not a default Saga compensating chain
