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
│   Saga Orchestration · Command Dispatch · Flow Strategy   │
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
| `device-job-type` | Shared constants (`TaskType`/`TaskStep`/`TaskStatus`), DTOs, POs, device events |
| `device-job-domain` | Domain core: aggregates (`Task`), commands (`*Command`), domain events (`*Event`), port definitions |
| `device-job-application` | Application orchestration: Saga (`TaskSaga`), command handlers (`CommandDispatcher`), flow strategy (`TaskFlowStrategy`) |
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
- Events drive the Saga for next-step orchestration
- Uses **Guava EventBus** to pass events between domain and application layers

**Typical command flow:**
```
TaskCreatedCommand → Task.handle() → TaskCreatedEvent
                                                ↓
                                TaskSaga listens to event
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

## 🧭 Saga Orchestration Layer

`TaskSaga` is the **orchestration hub** for the entire task workflow, located in the application layer (`device-job-application`). It subscribes to all domain events via Guava EventBus `@Subscribe` and drives the task forward step by step.

### Saga Responsibilities

| Capability | Description |
|------------|-------------|
| **Event Listening** | Subscribes to 17 domain events covering the full task lifecycle |
| **Command Dispatch** | Sends the next command back to the domain layer via `CommandDispatcher` |
| **Strategy Delegation** | Calls `BurnTaskFlowStrategy` to determine the next step based on current event + task type |
| **Device Invocation** | Calls physical devices via `DeviceExecution` port for move/burn/return operations |
| **Error Handling** | On any step failure, Saga terminates the flow and marks the task as FAILED |

### Orchestration Example — BURN Type

```
TaskSaga listens        → Dispatches command       → Next event
───────────────────────────────────────────────────────────────
TaskCreatedEvent        → ResourcesAllocatedCommand   → ResourcesAllocatedEvent
ResourcesAllocatedEvent → DiscMoveStartedCommand      → DiscMoveStartedEvent
DiscMoveStartedEvent    → [calls DeviceExecution.moveDisc()]
DiscMoveSucceededEvent  → BurnStartedCommand          → BurnStartedEvent
BurnStartedEvent        → [calls DeviceExecution.burn()]
BurnSucceededEvent      → DiscReturnStartedCommand    → DiscReturnStartedEvent
DiscReturnStartedEvent  → [calls DeviceExecution.returnDisc()]
DiscReturnSucceededEvent → Task completed (COMPLETED)
```

### Branching — `BurnTaskFlowStrategy`

```java
// After resource allocation: CLEANUP → CleanStartedCommand, others → DiscMoveStartedCommand
afterResourcesAllocated → CLEANUP ? CleanStartedCommand : DiscMoveStartedCommand

// After burn succeeds: MIGRATE → MigrateStartedCommand, others → DiscReturnStartedCommand
afterBurnSucceeded → MIGRATE ? MigrateStartedCommand : DiscReturnStartedCommand
```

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
TaskSaga ──→ ResourcesAllocatedCommand
     │
     ▼
ResourcesAllocatedEvent ──→ TaskReadSyncListener ──→ UPDATE disc_id/drive_id
     │
     ▼
TaskSaga ──→ DiscMoveStartedCommand
     │
     ▼
DiscMoveStartedEvent ──→ TaskSaga ──→ DeviceExecution.moveDisc()
     │                                      │
     │                                      ▼
     │                              DeviceOperator.placeDisc() → DeviceResult
     │                                      │
     │                                      ▼
     │                              eventBus.post(DiscMoveCompleted)
     │                                      │
     ▼                                      ▼
DiscMoveSucceededEvent ◄────────── DiscMoveCommandListener
     │
     ├──→ TaskReadSyncListener ──→ UPDATE MOVE_IN → SUCCESS
     │
     └──→ BurnTaskFlowStrategy ──→ BurnStartedCommand
                                         │
                                         ▼
                                       ... (burn → disc return)
```

### Full Event Chain Reference

```
User trigger → TaskCreatedEvent
  → Saga: allocate resources → ResourcesAllocatedEvent
    → SyncListener: write discId/driveId
    → Strategy: next = DiscMoveStartedCommand
  → Saga: notify device to move disc → DeviceExecution.moveDisc()
    → Adapter: deviceOperator.placeDisc()
    → Device event: DiscMoveCompleted → DiscMoveCommandListener
  → Saga: disc move succeeded → DiscMoveSucceededEvent
    → SyncListener: update MOVE_IN status
    → Strategy: next = BurnStartedCommand
  → Saga: notify device to burn → DeviceExecution.burn()
    → Adapter: deviceOperator.startBurn()
    → Device event: BurnCompleted → listener
  → Saga: burn succeeded → BurnSucceededEvent
    → SyncListener: update BURN status
    → Strategy: next = DiscReturnStartedCommand (or MigrateStartedCommand)
  → Saga: notify device to return disc → DeviceExecution.returnDisc()
    → Adapter: deviceOperator.returnDisc()
    → Device event: DiscReturnCompleted → listener
  → Saga: disc return succeeded → DiscReturnSucceededEvent
    → SyncListener: update MOVE_OUT/MIGRATE status + group status = COMPLETED
```

### Event Bus Model

Two event buses work together:

```
┌────────────────────────────────────────────────────┐
│                  Domain Event Bus                    │
│              (Guava EventBus)                       │
│                                                      │
│  TaskCreatedEvent → [TaskSaga, TaskReadSyncListener] │
│  ResourcesAllocatedEvent → [same]                    │
│  DiscMoveSucceededEvent → [same]                     │
│  BurnSucceededEvent → [same]                         │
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
| Domain Event Definitions | `device-job-domain/.../event/burn/*.java` |
| Command Definitions | `device-job-domain/.../command/burn/*.java` |
| Saga Orchestration | `device-job-application/.../saga/TaskSaga.java` |
| Flow Strategy | `device-job-application/.../strategy/impl/BurnTaskFlowStrategy.java` |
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
5. **Saga orchestration** — cross-step flows are orchestrated by Saga for eventual consistency
