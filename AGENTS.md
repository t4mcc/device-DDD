# Device-Job Agent Guide

## Structure

- Java 17, Spring Boot 3.5, Maven multi-module; package root is `org.dxy`. The Maven modules are listed in the root `pom.xml`; `device-job-ui` is a separate Vue 3/Vite app.
- `device-job-domain` contains aggregates, value objects, domain services, events, and ports; `device-job-case` contains use cases, scheduling, cross-aggregate orchestration, and transactions; `device-job-infrastructure` implements persistence and external ports; `device-job-trigger` contains HTTP/WebSocket entrypoints; `device-job-app` contains startup/configuration/Flyway; `device-job-type` contains DTO/PO/VO; `device-job-admin` is a separate RuoYi application.
- README architecture sections describe retired modules and process models; use current source and this file when they conflict.
- Keep aggregate rules in aggregates, cross-aggregate rules in domain services, and multi-step orchestration in the application layer. The domain must not access repositories, Spring, or third-party SDKs.
- Value objects use `record + @Builder`; aggregates/entities use Lombok classes. Keep code comments in Chinese and type/method/variable names in English.

## Domain Constraints

- Invalid arguments use `IllegalArgumentException`; violated business rules use `org.dxy.domain.exception.DomainException`. Let domain exceptions propagate; do not wrap them again in the application layer.
- `CreateTaskUseCase` is the only task creation entrypoint. The application layer generates `TaskId`; controllers and `CreateTaskCommand` must not create or accept it. `TaskSpec` stores resource IDs only, never other aggregate objects.
- `TaskScheduler` is the only task scheduling entrypoint. A new task type must be wired through `TaskType`, `TaskSpec`, `TaskFactory`, creation strategy, executor, typed DTO/controller endpoint, and scheduler event subscription. Do not restore `TaskDispatcher`.
- `TaskScheduler` is bean `deviceTaskScheduler` with `@Order(100)`; `TaskTerminationPolicy` is `@Order(0)`. Scheduling is per-device and serial; recovery and the default 30-second sweep handle pending tasks. The PM watchdog defaults to 60 seconds.
- Burn/Scan/Migrate use persisted `ProcessInstance`; an interrupted instance with non-empty `inFlightAction` requires manual handling and must not replay hardware actions. MOVE does not use `ProcessInstance`; termination releases resources and does not add LIFO compensation.
- CLEAN creation events are not subscribed by the scheduler; startup recovery and the 30-second sweep find pending CLEAN tasks. Automatic file cleanup uses `FileCleanupPort` asynchronously and does not create device-queue CLEAN tasks.
- The file model is `Bucket -> OperationStrategy -> LogicalDisc`: bucket and strategy are 1:1; a logical disc stores only strategy ID and creation-time capacity; the first logical disc freezes strategy changes and buckets cannot be deleted.
- File allocation uses `BlockLocation` for location and `BlockSize` for size; `allocatedBytes()` is 64-KB aligned. Lock all OPEN discs for the strategy, prefer placing the whole file on one disc, then use descending-size Best-Fit Decreasing allocation. The application implements `LogicalDiscAllocationContext` and creates/saves disc aggregates; blocks are indivisible and files have no fixed disc-count limit.
- Physical file placement comes from block mappings. `logical_disc_file.cross_disc` is authoritative; `file_cross_disc` is a redundant index for cross-disc files. Cross-disc files can be archived only after every involved disc completes.
- `LogicalDisc` states are only `OPEN`, `SEALED`, and `COMPLETED`; do not reintroduce `burnTaskId`, error fields, file-block ownership in `File`, old snapshots, or read-model projection tables.
- Domain events are exposed through `pullEvents()` and published by the application after commit. Controllers and repositories must not publish them directly.
- Device status uses native WebSocket at `/ws/devices`; do not replace it with frontend polling. `DefaultDeviceOperator` and `DefaultObjectStorage` are success-returning stubs, not real hardware/object-storage execution.

## Commands and Runtime

- On Windows use the Maven Wrapper and Java 17; `mvn` may not be on PATH. Set `JAVA_HOME` to the installed JDK 17 before building.
- Default backend verification (no tests): `./mvnw.cmd -pl device-job-app -am -DskipTests compile`. After deleting/renaming sources use `./mvnw.cmd -pl device-job-app -am -DskipTests clean compile` to avoid stale classes.
- Run the backend after building/installing the reactor: `./mvnw.cmd -pl device-job-app -am -DskipTests install`, then `./mvnw.cmd -pl device-job-app spring-boot:run "-Dspring-boot.run.profiles=dev"`. The entrypoint is `org.dxy.app.Application`, port `8081`.
- Do not run or modify tests unless explicitly requested. When requested, use the wrapper; focused example: `./mvnw.cmd -pl device-job-case -am test "-Dtest=CreateTaskUseCaseImplTest"`.
- Dev startup expects MySQL at `127.0.0.1:3306/device-job` with `root`/`123456`; Flyway runs automatically. RabbitMQ defaults to `127.0.0.1:5672`, and OTLP tracing defaults to `localhost:4318`.
- Flyway scripts are in `device-job-app/src/main/resources/db/migration`; current head is V66, so new migrations start at V67. Add migrations; do not edit history. Dev uses `out-of-order: true` and `validateOnMigrate: false`.
- Frontend uses pnpm (`device-job-ui/pnpm-lock.yaml`): `cd device-job-ui`, `pnpm install`, `pnpm dev`. Vite defaults to port `8848`; development proxies `/devicejob` and `/api/device` to backend `8081`.
- Frontend checks are `pnpm run type:check` and `pnpm run lint:eslint`; the latter runs ESLint with `--fix`. Build with `pnpm run build:dev`, `pnpm run build:test`, or `pnpm run build:pro`.
- OpenSpec changes live in `openspec/changes/`; validate with `openspec.cmd validate <change-name> --strict`. Related commands and skills are under `.opencode/commands/opsx-*` and `.opencode/skills/openspec-*`.
