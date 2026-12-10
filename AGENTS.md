# Device-Job Agent Guide

## Structure

- Java 17, Spring Boot 3.5, Maven multi-module; package root is `org.dxy`. The Maven modules are listed in the root `pom.xml`; `device-job-ui` is a separate Vue 3/Vite app.
- `device-job-domain` contains aggregates, value objects, domain services, events, and ports; `device-job-case` contains use cases, scheduling, cross-aggregate orchestration, and transactions; `device-job-infrastructure` implements persistence and external ports; `device-job-trigger` contains HTTP/WebSocket entrypoints; `device-job-app` contains startup/configuration/Flyway; `device-job-type` contains DTO/PO/VO; `device-job-admin` is a separate RuoYi application.
- Both READMEs describe retired `device-job-application`, command dispatchers, and read projections; use current source and module POMs for architecture.
- Keep aggregate rules in aggregates, cross-aggregate rules in domain services, and orchestration/transactions in `device-job-case`. Keep new domain logic independent of repositories, Spring, and third-party SDKs; wire domain services in `device-job-app/.../config/DomainServiceConfig.java`.
- Value objects use `record + @Builder`; aggregates/entities use Lombok classes. Keep code comments in Chinese and type/method/variable names in English.

## Domain Constraints

- Invalid arguments use `IllegalArgumentException`; violated business rules use `org.dxy.domain.exception.DomainException`. Let domain exceptions propagate; do not wrap them again in the application layer.
- `CreateTaskUseCase` is the only task creation entrypoint. The application layer generates `TaskId`; controllers and `CreateTaskCommand` must not create or accept it. `TaskSpec` stores resource IDs only, never other aggregate objects.
- `Task` stores only task identity, specification, executor device, and lifecycle status. Task creation has no request-key idempotency. Failure details are read-model fields on `task`, accessed through `TaskFailureStore` and persisted from `TaskFailedEvent`, not stored in the aggregate.
- `TaskScheduler` is the only task scheduling entrypoint. A new task type must be wired through `TaskType`, `TaskSpec`, `TaskFactory`, creation strategy, executor, typed DTO/controller endpoint, and scheduler event subscription. Do not restore `TaskDispatcher`.
- `TaskScheduler` is bean `deviceTaskScheduler` with `@Order(100)`; `TaskTerminationPolicy` is `@Order(0)` so resources are released before the next task starts. Scheduling is per-device and serial; startup recovery and the default 30-second sweep handle pending tasks.
- Burn/Scan/Migrate use persisted `ProcessInstance`; an interrupted instance with non-empty `inFlightAction` requires manual handling and must not replay hardware actions. MOVE uses a persisted move process to record source/target and lifecycle; its failures converge through the task termination policy and are not retried automatically. Termination releases resources and does not add LIFO compensation.
- CLEAN creation events are not subscribed by the scheduler; startup recovery and the 30-second sweep find pending CLEAN tasks. Automatic file cleanup uses `FileCleanupPort` asynchronously and does not create device-queue CLEAN tasks.
- The file model is `Bucket -> OperationStrategy -> LogicalDisc`: bucket and strategy are 1:1; a logical disc stores only strategy ID and creation-time capacity; the first logical disc freezes strategy changes and buckets cannot be deleted.
- File allocation uses `BlockLocation` for location and `BlockSize` for size; `allocatedBytes()` is 64-KB aligned. The application locks the strategy and its OPEN discs and implements `LogicalDiscAllocationContext` to create/save discs; blocks are indivisible and files have no fixed disc-count limit.
- Allocation uses Next Fit: consume OPEN discs by ascending ID and blocks in original order. If the next aligned block cannot fit, seal the current disc with its real used capacity and advance; never backfill the tail. Exact-full discs seal immediately; a partial final disc stays OPEN. Do not restore whole-file shortcuts, size thresholds, scoring, or packing solvers.
- `LogicalDiscAllocation.usedDiscs` contains actual carriers; `changedDiscs` also includes old discs sealed without receiving this file's blocks. Save and publish events from all changed discs; derive cross-disc status only from block locations.
- Physical file placement comes from block mappings. `logical_disc_file.cross_disc` is authoritative; `file_cross_disc` is a redundant index for cross-disc files. Cross-disc files can be archived only after every involved disc completes.
- `LogicalDisc` states are only `OPEN`, `SEALED`, and `COMPLETED`; do not reintroduce `burnTaskId`, error fields, file-block ownership in `File`, old snapshots, or read-model projection tables.
- Domain events are exposed through `pullEvents()`; publish transactional changes from the application after commit, as in `CreateTaskUseCaseImpl`. Controllers and repositories must not publish them directly.
- Guava subscribers must implement `org.dxy.cases.listener.EventListener<...>` as well as annotate handlers with `@Subscribe`: `GuavaConfig` registers only beans implementing that interface, after all singletons initialize. Preserve listener ordering.
- Device status uses native WebSocket at `/ws/devices`; do not replace it with frontend polling. `DefaultDeviceOperator` and `DefaultObjectStorage` are success-returning stubs, not real hardware/object-storage execution.

## Commands and Runtime

- On Windows use the Maven Wrapper and Java 17; `mvn` may not be on PATH. Set `JAVA_HOME` to the installed JDK 17 before building.
- Default backend verification (no tests): `./mvnw.cmd -pl device-job-app -am -DskipTests compile`. After deleting/renaming sources use `./mvnw.cmd -pl device-job-app -am -DskipTests clean compile` to avoid stale classes.
- Run the backend after building/installing the reactor: `./mvnw.cmd -pl device-job-app -am -DskipTests install`, then `./mvnw.cmd -pl device-job-app spring-boot:run "-Dspring-boot.run.profiles=dev"`. The entrypoint is `org.dxy.app.Application`, port `8081`.
- Do not run or modify tests unless explicitly requested. Focused reactor test: `./mvnw.cmd -pl device-job-case -am test "-Dtest=CreateTaskUseCaseImplTest" "-Dsurefire.failIfNoSpecifiedTests=false"`; the last option lets dependency modules with no matching test pass.
- Dev is the default Spring profile. It expects MySQL at `127.0.0.1:3306/device-job` with `root`/`123456`; Flyway runs automatically. RabbitMQ defaults to `127.0.0.1:5672` (logical-disc MQ is disabled by default); OTLP tracing targets `localhost:4318`.
- Flyway scripts are in `device-job-app/src/main/resources/db/migration`; add migrations without editing history. Inspect the highest version before choosing the next number (currently V66). Dev enables `out-of-order` and disables `validateOnMigrate`, so startup does not verify migration checksums.
- Frontend uses pnpm (`device-job-ui/pnpm-lock.yaml`): `cd device-job-ui`, `pnpm install`, `pnpm dev`. Vite runs on `8848`. `.env.development` proxies `/devicejob` and `/api/device` to `8081`, but `/api/admin` to the separate admin backend on `80`; `build/proxy.ts` strips each prefix and enables WebSocket forwarding.
- Frontend checks: `pnpm run type:check`, `pnpm run lint:eslint` (auto-fixes files). Prettier/Stylelint scripts and the frontend pre-commit hook also rewrite files. Builds (`pnpm run build:dev`, `build:test`, `build:pro`) run `vue-tsc` before Vite.
- Avoid using `pnpm commit` as a local check: its script stages everything and pushes to the remote.
- OpenSpec changes live in `openspec/changes/`; validate with `openspec.cmd validate <change-name> --strict`. Related commands and skills are under `.opencode/commands/opsx-*` and `.opencode/skills/openspec-*`.
