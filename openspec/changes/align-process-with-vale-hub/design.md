## Context

参考项目 `com.vale.hub.cases.process` 采用完整的流程分层：

```text
cases/process
├── burn/        BurnStartProcess, BurnMoveProcess, BurnProcess, BurnReturnProcess, BurnTaskFinalizer
├── scan/        ScanStartProcess, ScanMoveProcess, ScanProcess, ScanReturnProcess, FlipProcess
├── manager/     BurnProcessManager, ScanProcessManager, MoveProcessManager, FetchProcessManager
├── executor/    MoveProcessExecutor, MovePositionService, DevicePositionResolver,
│                ScanResultTransactionService, ScanTaskFinalizer
└── handler/     DeviceResultHandler, DeviceResultHandlerFactory
```

domain 侧对应 `Burn`、`Scan`、`Move`、`Fetch`、`Flip` 流程聚合，所有流程共用一张流程表。

当前 `device-job` 用通用 `ProcessInstance` + `burn/scan/migrate/move` 下的 `ProcessAction/Definition/Manager`，流程阶段、回执路由、设备命令和任务终态耦合在一个 manager 中，难以扩展到参考项目的完整结构。

## Goals / Non-Goals

**Goals:**

- 按参考项目拆分 process 层：burn/scan/manager/executor/handler。
- domain 侧每类流程一个聚合，共用一张流程表。
- 设备回执通过 `DeviceResultHandlerFactory` 按任务类型路由。
- 调度层按任务类型拆执行策略与资源策略。

**Non-Goals:**

- 不改变 `Task`/`TaskSpec`/`TaskScheduler` 的对外语义。
- 不重写现有设备协议和 PLC 适配层。
- 不在本次实现前端页面。
- 不把策略配置（`OperationStrategy`）合并进流程聚合；策略仍由上层读取后传入流程。

## Decisions

### 1. 流程聚合按业务类型拆分

新增 domain 流程聚合：

- `Burn`：刻录结果、光盘、光驱、逻辑盘、盘面、成功/失败。
- `Scan`：扫描结果、光盘、光驱、扫描数据。
- `Move`：源位置、目标位置、机械手、盘面、尝试次数。
- `Fetch`：回迁流程、光盘、光驱、逻辑盘。
- `Flip`：翻盘流程、翻盘器、盘面。

每个聚合只维护自身状态与业务字段，不直接发布设备命令。

### 2. 单流程表 + processType 区分

所有流程聚合映射同一张 `process_record` 表：

- `id`（processId）、`task_id`、`process_type`、`status`、业务字段（disc_id、drive_id、logical_disc_id、arm_id、source/target、side、attempts 等）、`create_time`、`update_time`。
- 通过 `ProcessRepository.getBurn/getMove/getScan/...` 按类型读取；`process_type + id` 唯一。
- 备选：每类流程一张表。放弃，因为参考项目已证明单表更利于统一查询和任务关联。

### 3. 设备回执走 handler 工厂

`DeviceResultHandlerFactory` 注入所有 `DeviceResultHandler`，按 `TaskType` 建立映射。设备回执只携带 `taskId`/`processId`，工厂先读任务类型，再找 manager；manager 再按 `processId` 加载对应聚合。

- manager 只做业务路由和阶段切换，不直接处理设备命令。
- 重复/过期回执在 manager 内按 `processId + taskId + status` 幂等忽略。

### 4. executor 负责设备命令与位置换算

- `MoveProcessExecutor` 统一启动/完成/失败 Move，先持久化再发布设备命令。
- `DevicePositionResolver` 把内部 `DiscLocation` 换算成设备协议位置。
- `MovePositionService` 在移盘成功后更新光盘位置。
- `ScanResultTransactionService` 处理扫描结果的落库事务。
- `ScanTaskFinalizer`/`BurnTaskFinalizer` 统一任务终态。

### 5. 调度层拆执行策略与资源策略

- `TaskExecutionStrategyFactory` 按 `TaskType` 选择 `BurnTaskStrategy`/`ScanTaskStrategy`/`MoveTaskStrategy`/`FetchTaskStrategy`/`CleanTaskStrategy`。
- `TaskResourceSelector` 按任务类型选择 `DiscDriveTaskResourceStrategy`/`ScanTaskResourceStrategy`/`NoResourceTaskResourceStrategy`。
- `TaskScheduler` 只做“取任务 → 分配资源 → 选策略 → 启动”，不内联业务流程。

### 6. 替换现有通用流程模型

- 删除/迁移 `ProcessInstance` 通用模型和 `burn/scan/migrate/move` 下的旧 `ProcessAction/Definition` 包。
- `MIGRATE` 映射到 `Fetch` 流程；`MOVE` 映射到 `Move` 聚合（不再是单步 handler）。
- 保留 `ProcessQueryService` 的只读查询能力，改为统一流程表查询。

## Risks / Trade-offs

- **[大范围重构]** → 分阶段迁移：先 Move/Burn，后 Scan/Fetch/Flip；每阶段保留旧流程读取兼容。
- **[流程表字段膨胀]** → 单表允许空字段，按 processType 解释；后续可按需拆读模型。
- **[设备回执幂等]** → manager 以 `processId + taskId + status` 做幂等校验。
- **[旧数据迁移]** → 新增迁移把 `process_instance` 记录按类型映射到新表；无法映射的记录保留只读查询。

## Migration Plan

1. 新增 domain 流程聚合与统一 `ProcessRepository`。
2. 新增 `process_record` 表迁移，迁移旧 `process_instance` 数据。
3. 重构 `cases/process` 为 burn/scan/manager/executor/handler。
4. 新增 scheduling strategy/resource 策略并接入 `TaskScheduler`。
5. 设备回执入口切到 `DeviceResultHandlerFactory`。
6. 回滚：恢复旧 process 包和回执入口，保留新表只读。

## Open Questions

- `Fetch`（回迁）与现有 `MIGRATE` 的命名是否统一为 `Fetch`，需业务确认。
- `Flip` 是否作为独立聚合还是 Scan 内部阶段，参考项目独立建模，本设计先独立。
- 旧 `process_instance` 数据迁移的字段映射需要按现有生产数据核对。
