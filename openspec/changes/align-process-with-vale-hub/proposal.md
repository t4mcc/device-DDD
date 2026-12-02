## Why

当前 `device-job` 的 process 层用通用 `ProcessInstance` + 每种任务一套 `ProcessAction/Definition/Manager`，流程阶段、设备回执分发、移盘执行和任务终结混在一起，难以扩展多业务（刻录/扫描/移盘/回迁）和单流程表模型。

参考项目 `com.vale.hub.cases.process` 已经采用更清晰的结构：按 burn/scan 分流程阶段，manager/executor/handler 分层，domain 侧每类流程一个聚合（Burn/Scan/Move/Fetch/Flip），底层只落一张流程表。本次按该结构对齐当前项目，形成完整、可扩展的 process 体系。

## What Changes

- **BREAKING**：process 层从“通用 ProcessInstance + 每类型 Action/Definition”重构为参考项目的结构：
  - `cases/process/burn`：刻录启动、移动、刻录结果、归还、任务终结阶段
  - `cases/process/scan`：扫描启动、移动、扫描结果、归还、翻盘阶段
  - `cases/process/manager`：Burn/Scan/Move/Fetch ProcessManager
  - `cases/process/executor`：MoveProcessExecutor、MovePositionService、DevicePositionResolver、ScanResultTransactionService、ScanTaskFinalizer
  - `cases/process/handler`：DeviceResultHandler + DeviceResultHandlerFactory
- domain 侧新增流程聚合：`Burn`、`Scan`、`Move`、`Fetch`（回迁）、`Flip`，各自维护流程状态和业务字段。
- 统一流程持久化：所有流程聚合映射到一张流程表（按 `processType` + `processId` 区分），替代当前按业务拆分的流程记录。
- 任务调度按业务拆分执行策略：`BurnTaskStrategy`、`ScanTaskStrategy`、`MoveTaskStrategy`、`FetchTaskStrategy`、`CleanTaskStrategy`，由 `TaskExecutionStrategyFactory` 选择。
- 资源选择按任务类型拆分：`DiscDriveTaskResourceStrategy`、`ScanTaskResourceStrategy`、`NoResourceTaskResourceStrategy`。
- 保留现有 `Task`/`TaskSpec`/`TaskScheduler` 入口语义，逐步迁移 BURN/SCAN/MIGRATE/MOVE 到新 process 聚合。

## Capabilities

### New Capabilities

- `process-aggregate`: Burn/Scan/Move/Fetch/Flip 流程聚合、流程状态与单流程表模型。
- `process-orchestration`: 按 burn/scan/manager/executor/handler 拆分的应用层流程编排与设备回执分发。
- `process-scheduling`: 按任务类型拆分的执行策略与资源选择策略。

### Modified Capabilities

<!-- openspec/specs/ 当前没有既有主规格需要修改。 -->

## Impact

- `device-job-domain`：新增 Burn/Scan/Move/Fetch/Flip 流程聚合、流程状态值对象与统一 `ProcessRepository` 端口。
- `device-job-case`：重构 `org.dxy.cases.process` 为 burn/scan/manager/executor/handler；新增 scheduling strategy/resource 策略。
- `device-job-infrastructure`：新增统一流程表 PO/Mapper/Converter/Repository；设备回执路由适配。
- `device-job-trigger`：设备回执入口改为通过 `DeviceResultHandlerFactory` 路由。
- `device-job-app`：新增 Flyway 迁移（统一流程表、旧流程数据迁移）。
- 测试：流程聚合状态、回执路由、移盘/扫描/刻录阶段、单流程表持久化。
