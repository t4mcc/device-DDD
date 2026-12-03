# Device-Job

**English** | [简体中文](README.md)

> A project that aims to be a **DDD best-practice** reference for industrial device task scheduling.
>
> It uses a real optical-disc production line to answer one question: what should a domain model look like when business rules, hardware state, and long-running workflows are tightly intertwined?

---

## Project Positioning

The optical-disc production line served by Device-Job consists of a rotating drum, magazines, drives, a robotic arm, and optical discs. The platform translates business intents such as burning, scanning, migrating, picking, returning, and flipping into safe, recoverable sequences of device actions.

This is not a demo written merely to showcase DDD. It is an engineering project shaped by production constraints:

- **Rule-intensive**: device exclusivity, per-device serialization, single-disc robotic arm limits, and tray-state interlocks.
- **State-sensitive**: disc location, drive load state, robotic arm state, and process progress must remain consistent at all times.
- **Long-running**: a single burn spans multiple hardware actions, including disc movement, burning, and return.
- **Real external dependencies**: PLCs, object storage, and message channels can fail or time out.

The goal is therefore to provide a reviewable, discussable, and continuously evolving DDD reference: **not a list of patterns used, but evidence that every business rule has exactly one home.**

---

## Principles

1. **Ubiquitous language first**: names in code come from the domain, not from database tables or UI fields.
2. **Write each rule once**: aggregates own their invariants, domain services own cross-aggregate rules, and the application layer owns process progression.
3. **Clear model boundaries**: aggregates reference each other only by identity, never by holding complete objects.
4. **Replaceable outside world**: hardware, storage, and messaging are accessed through ports, so the domain layer is unaware of concrete implementations.
5. **Failure is part of the workflow**: long-running processes must be interruptible, recoverable, and open to manual intervention instead of assuming everything succeeds.

---

## DDD Terminology in This Project

| Term | Plain meaning | How this project applies it |
|------|---------------|-----------------------------|
| **Bounded context** | A word has one meaning within a boundary | Device, task, file, and process are modeled independently |
| **Aggregate / aggregate root** | A consistency boundary; outsiders reference only the root | Device, disc, drive, magazine, task, process, file, and more |
| **Entity** | Has identity, a lifecycle, and mutable state | The drum and robotic arm inside a device |
| **Value object** | No identity; defined by its attributes and immutable | Disc location, slot position, capacity, block size, task code |
| **Domain service** | A business rule that belongs to no single aggregate | Disc movement coordination, logical-disc allocation, strategy-to-magazine binding |
| **Domain event** | A business fact that has already happened | Task creation, resource allocation, device action completion, process completion |
| **Repository** | A persistence abstraction organized around aggregates | Reads and writes by aggregate root without leaking database details |
| **Ports and adapters** | The domain declares *what* it needs; infrastructure provides *how* | Device execution, object storage, file cleanup, code generation |
| **Application service / use case** | Orchestration and transaction boundary for one business operation | Creating a task, manual device control, cancelling a task |
| **Process orchestration** | Advances business across steps and aggregates | Burn, scan, move, fetch, and flip processes |
| **Strategy** | A replaceable business decision point | Task creation, task execution, resource selection |
| **Read model** | Data shaped for queries and the UI | The query side organizes display data independently instead of putting read logic into aggregates |
| **Invariant** | A rule that must hold at all times | A disc has exactly one location, the robotic arm carries one disc, a device runs one task at a time |

---

## Layering and Dependencies

```text
┌──────────────────────────────────────────────┐
│  Interface layer: HTTP / WebSocket / messaging │
├──────────────────────────────────────────────┤
│  Application layer: use cases, scheduling,     │
│  process orchestration, transactions, events   │
├──────────────────────────────────────────────┤
│  Domain layer: aggregates, entities, value     │
│  objects, domain services, domain events       │
│  Port definitions (repositories / hardware)     │
├──────────────────────────────────────────────┤
│  Infrastructure layer: persistence, device     │
│  adapters, object storage, push notifications   │
└──────────────────────────────────────────────┘
```

Dependencies always point toward the domain:

- The **domain layer** expresses business rules only and does not depend on a specific database, message broker, or hardware SDK.
- The **application layer** organizes use cases and processes, owns transaction boundaries and event publication, and carries no business rules.
- The **infrastructure layer** implements domain ports and keeps MyBatis, WebSocket, PLC, and other details outside the core.
- The **interface layer** performs protocol translation only and never manipulates aggregates directly.
- **Bootstrap and configuration** wire domain services, the event bus, and database migrations.
- The frontend and admin console are separate applications and do not couple to the backend domain model.

---

## Domain Model at a Glance

### Device context

- **Device**: the physical unit of the production line, containing the drum and the robotic arm as child entities.
- **Drive**: an exclusive resource that maintains its own busy, fault, and tray states.
- **Magazine**: a disc container that maintains its open/closed state and slot geometry.
- **Robotic arm**: a single-disc transport mechanism that maintains only its own idle, carrying, and fault states.
- **Disc**: the single source of truth for location. It moves between magazines, drives, and the robotic arm; no other component keeps a second copy of its location.

### Task context

- **Task**: stores only task identity, type-specific specification, and lifecycle status. It does not bind to an execution device up front.
- **Task specification**: expresses the resources required by each task type, such as a disc, drive, magazine, file, or logical disc.
- **Task factory**: ensures every task type is created consistently and emits the corresponding creation event.

### File context

- **Bucket**, **write strategy**, **logical disc**, **file**, and **block** form the file lifecycle model.
- A logical disc records only its strategy and capacity at creation time; file allocation works in blocks, and a block is indivisible.
- A file may span multiple discs. Cross-disc state is derived from the actual block locations rather than maintained as a second source of truth.

### Process context

- **Burn, scan, move, fetch, and flip** each have their own process aggregate.
- Each process cares only about its own stages, resources, and lifecycle. There is no shared "one process model to rule them all."
- Process state is a business fact, not a temporary variable inside a scheduler.

### Three key modeling rules

1. **One authority for disc location**: location belongs to the disc. Drives, the robotic arm, and magazines describe only their own state.
2. **Tasks do not specify devices**: a task declares what resources it needs; the device is derived from those resources at execution time and tasks are scheduled serially per device.
3. **Aggregates reference identities only**: collaboration happens through domain services or application orchestration, never by embedding another aggregate.

---

## Domain Services: Home of Cross-Aggregate Rules

When a rule spans multiple aggregates and putting it inside any one aggregate would skew responsibilities, this project uses a domain service:

- **Disc movement coordination**: the disc, source container, target container, and robotic arm must jointly satisfy preconditions, and all their states are settled together after execution.
- **Logical-disc allocation**: available logical discs are consumed in order, blocks are written in their original order, and capacity and sealing rules are expressed in one place.
- **Strategy-to-magazine binding**: constraints between a strategy's usable range and magazine ownership belong to no single aggregate.

Domain services stay pure: they obtain capabilities through parameters and ports, depend on no repository implementation, and do not depend on Spring.

---

## Repositories and Ports

- Repositories are organized around **aggregates**, not tables.
- Reading an aggregate returns a complete business object; callers see no PO, SQL, or cache.
- External capabilities are expressed as ports: device execution, object storage, file cleanup, and task-code generation.
- Adapters translate ports into concrete technologies, so replacing hardware or storage does not require domain changes.
- **The transaction boundary lives in the application layer**: domain objects own state and rules, while use cases control commit and rollback.

---

## Application Layer: Use Cases, Scheduling, and Orchestration

The application layer does three things, and only three:

1. **Organize use cases**: each business operation has a clear entry point that loads aggregates, invokes domain capabilities, and persists results.
2. **Schedule tasks**: tasks run serially per device, pending tasks are recovered at startup, and a periodic sweep catches anything missed.
3. **Orchestrate processes**: domain events are translated into the next business action to move long-running processes forward.

Several deliberate decisions:

- **One entry point for task creation**: task identity and task code are generated by the application layer; the interface layer cannot assemble aggregates on its own.
- **Device resolution at runtime**: tasks do not store a device field. The scheduler derives the owning device from task resources.
- **Processes split by type**: burn, scan, move, fetch, and flip each have their own process model and stage orchestration, avoiding an ever-growing generic process class.
- **No replay after interruption**: processes involving hardware actions enter manual handling after interruption instead of blindly retrying actions that may already have executed.
- **Publish events after commit**: aggregates complete state changes first, and the application layer publishes domain events after the transaction commits.

---

## Event-Driven Consistency

- Domain events express facts that have already happened. They are produced by aggregates and published by the application layer.
- Subscribers may advance a process, synchronize state across aggregates, or push real-time changes to the UI.
- Cross-aggregate consistency is **eventual**; strong consistency is kept inside a single aggregate.
- Device state is pushed over native WebSocket, so the frontend does not have to guess device state by polling.
- Failure events are first-class citizens: they drive fault marking, process termination, and manual intervention.

---

## Key Design Decisions

| Decision | Rationale |
|----------|-----------|
| Tasks do not store an execution device | A device is an execution-time resource; binding it early couples the task model to scheduling details |
| The disc owns its location | Prevents drives, the robotic arm, and magazines from keeping conflicting copies |
| Drives and the robotic arm track only their own state | Physical components should not keep books for other components; single responsibility is what makes consistency possible |
| Processes are split into aggregates by business action | Each process type has different rules and recovery strategies; a generic process model erodes business semantics |
| File allocation works in blocks | Blocks are indivisible, which makes cross-disc placement and capacity calculation deterministic |
| Events are published after commit | Prevents the false fact of an event being published while the transaction rolls back |
| Hardware actions and state settlement are separate | Confirm the hardware fact first, then update domain state, so failures can enter compensation or manual handling |

---

## How to Read This Project

Read in the order of **business → model → orchestration → infrastructure**:

1. **Start with the business story**: what devices and states a burn task passes through from creation to completion.
2. **Then examine aggregate boundaries**: which rules were placed inside aggregates and which were deliberately left outside.
3. **Then look at domain services**: why cross-aggregate rules were not forced into a single aggregate.
4. **Then read use cases and processes**: how one business operation organizes transactions and how processes advance from events.
5. **Finally inspect adapters**: which external dependencies are isolated by ports and what would change if they were replaced.

Use these questions to check whether the project truly practices DDD:

- Does each business rule exist in exactly one place?
- Can aggregates be understood and verified without starting a database or hardware?
- Does adding a task type or process require extension rather than scattering conditionals through the main flow?
- Can an external system be replaced without changing the domain layer?
- After a process failure, does the system know which actions may already have happened?

---

## Technology Stack

| Aspect | Choice |
|--------|--------|
| Language | Java 17 |
| Framework | Spring Boot 3.5 |
| Architecture | DDD + hexagonal architecture |
| Persistence | MyBatis-Plus + Flyway |
| Events | In-process domain event bus |
| Real-time communication | Native WebSocket |
| Frontend | Vue 3 + TypeScript + Vite |
| Admin console | Separate admin application |

---

## Quick Start

Prerequisites: JDK 17, MySQL, pnpm.

1) Create the database (`utf8mb4`; the name contains a hyphen, so use backticks):

```sql
CREATE DATABASE IF NOT EXISTS `device-job` DEFAULT CHARSET utf8mb4;
```

2) Build and start the backend (use `mvnw.cmd` on Windows and `./mvnw` on macOS/Linux):

```bash
./mvnw.cmd -pl device-job-app -am -DskipTests install
./mvnw.cmd -pl device-job-app spring-boot:run "-Dspring-boot.run.profiles=dev"
```

3) Start the frontend:

```bash
cd device-job-ui
pnpm install
pnpm dev
```

- Backend port: `8081`
- Frontend port: `8848`
- Database: `device-job` (development defaults to `root` / `123456`)
- The frontend reaches the backend and the separate admin service through Vite proxies

---

## Engineering Conventions

- Domain comments are written in Chinese; types, methods, and variables use English.
- Argument errors and business-rule violations use different exception types so callers can distinguish them.
- Domain exceptions propagate upward and are not wrapped again in the application layer.
- Database migrations are append-only; historical scripts are never modified.
- When adding a task type or process, prefer extending the model and strategies over adding conditionals to the main flow.

---

## Continuous Evolution

The goal of this project is not to "finish a system", but to keep answering:

- Can the domain boundaries become more precise?
- Which rules still leak into the application or infrastructure layers?
- Are process recovery and manual takeover safe enough?
- Can a newcomer understand the business by reading the domain code alone?

Treat it as a discussable DDD reference, not merely a service that runs.
