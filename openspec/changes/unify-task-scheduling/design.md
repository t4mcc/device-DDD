## Context

当前 `Task` 已经是统一模型，但调度仍分成两条路径：

- `MOVE` 和六个设备动作由 `TaskDispatcher` 直接交给专用 handler；
- `BURN` / `SCAN` / `MIGRATE` 各自有 Process Manager、definition、state、action 类。

这导致任务生命周期、整机锁、超时、恢复和“谁负责把任务推到终态”存在多套实现。用户要求所有 `TaskType` 都是普通任务，由统一调度器逐个调度；多步骤只是执行器内部实现，不是第二种任务模型。

## Goals / Non-Goals

**Goals:**

- 所有任务共用一个 `TaskScheduler` 和一个 `TaskExecutor` 契约。
- 每个宿主设备同一时间只执行一个任务。
- 任务统一为 `PENDING → RUNNING → SUCCESS/FAILED/CANCELLED`。
- 多步骤执行状态按任务持久化，不再形成“流程任务”分类。
- 任务创建、调度、恢复和超时都按 Task 维度处理。

**Non-Goals:**

- 不改变 HTTP 接口、领域事件字段、读模型列或前端协议。
- 不改变 `TaskSpec` 使用 ID 的资源模型。
- 不引入跨设备并行调度；当前仍是一台设备一个任务。
- 不修改测试；测试按当前约定延后。

## Decisions

### 决策 1：统一 `TaskScheduler`

- `TaskScheduler` 是唯一任务调度入口。
- 任务创建后进入 `PENDING`，调度器按 `hostDeviceId` 领取下一个待执行任务。
- 调度触发：
  - 任务创建事件；
  - 任务完成/失败/取消事件；
  - 应用启动恢复。
- 调度器不使用轮询；如果后续需要定时补扫，只作为兜底，不作为主路径。
- **理由**：所有任务共享同一套排队、锁和终态收敛逻辑。

### 决策 2：统一 `TaskExecutor` 契约

```text
TaskExecutor
  boolean supports(TaskType type)
  void execute(Task task)
```

- `BurnTaskExecutor` / `ScanTaskExecutor` / `MigrateTaskExecutor` / `MoveTaskExecutor`
- `OpenMagazineTaskExecutor` / `CloseMagazineTaskExecutor` / `PickDiscTaskExecutor` / `PlaceDiscTaskExecutor` / `EjectTrayTaskExecutor` / `RetractTrayTaskExecutor`
- 通过 `TaskExecutorRegistry` 按 `TaskType` 选择执行器，不使用任务类别分叉。
- 单步执行器直接执行并收敛终态；多步执行器内部推进步骤，但对调度器暴露同一个契约。
- **理由**：任务类型只决定执行策略，不再决定“是不是流程任务”。

### 决策 3：多步骤状态归入任务执行状态

- 不再用 Process Manager 代表任务类别。
- 保留/改造现有 `process_instance` 为通用的 `task_execution`（或继续使用同表，字段语义改为 taskId 维度）：
  - `taskId`
  - `currentStep`
  - `inFlightAction`
  - `deadline`
  - `status`
- 多步执行器负责推进 `task_execution`；单步执行器可以只写一条已完成记录或不写。
- 任务终态仍写 `Task`。
- **理由**：执行状态是任务内部细节，不应成为第二套任务模型。
- **备选**：保留 ProcessManager 作为执行器内部组件。允许，但不再作为任务分类或调度入口。

### 决策 4：整机锁由调度器统一管理

- 调度器在调用执行器前获取 `hostDeviceId` 对应的整机锁；任务结束释放。
- 同一宿主设备只允许一个 `RUNNING` 任务。
- 锁冲突时任务保持 `PENDING` 或失败，取决于是否允许排队；当前倾向保持 `PENDING`，等待下一次调度。
- **理由**：任务级调度器可以统一处理跨类型并发。

### 决策 5：移除分类术语和入口

- 删除 `TaskDispatcher` 中按 `DEVICE_ACTION` / MOVE / PM 的分支。
- 删除 `DeviceActionTaskHandler` 作为调度入口，改为 `TaskExecutor`。
- `MoveTaskHandler`、三个 Process Manager 不再由调度器按类别直接调用；它们的能力迁移到对应执行器。
- 文档、类名和任务列表不再使用“单步任务 / 流程任务”作为任务分类；只保留“任务”和“执行器”。
- **理由**：统一模型与调度语义，避免调用方继续按类别理解任务。

### 决策 6：外部契约保持不变

- 现有创建接口、任务读模型、领域事件字段不变。
- `TaskType` 仍是任务类型；不新增“单步/流程”字段。
- 前端仍看到统一任务列表。
- **理由**：这是内部调度重构，不改变用户可见任务语义。

## Risks / Trade-offs

- **[执行器职责变多]** → 多步执行器需要自己管理步骤和恢复；用统一 `TaskExecutionState` 约束。
- **[从 PM 迁移风险高]** → 先建立调度器和注册表，再逐个把现有 handler/PM 包装为执行器；保持行为不变。
- **[锁等待策略]** → 先采用“锁冲突保持 PENDING”，避免任务失败；后续可加优先级。
- **[恢复语义]** → 启动时扫描 `PENDING/RUNNING` 任务；`inFlightAction` 非空仍转人工，避免误重放硬件动作。
- **[测试延后]** → 生产代码先编译通过，测试后续按新调度器补齐。

## Migration Plan

1. 新增 `TaskScheduler`、`TaskExecutor`、`TaskExecutorRegistry`。
2. 把 `DeviceActionTaskHandler` 包装/拆成六个单步执行器。
3. 把 `MoveTaskHandler` 改为 `MoveTaskExecutor`。
4. 把三个 Process Manager 的任务入口改为执行器；内部 action 类保留为执行器细节。
5. `TaskDispatcher` 改为只触发 `TaskScheduler`，不再按类别路由。
6. 启动恢复和 Watchdog 改为按 Task 处理。
7. 回滚：恢复旧 dispatcher/PM 路由；任务表结构不变。

## Open Questions

- `process_instance` 是否直接重命名为 `task_execution`，还是保留表名只改语义？本次倾向重命名，避免“流程任务”概念残留。
- 多步执行器是否继续复用现有 `ProcessManager` 生命周期基类作为内部工具，还是完全拆掉？需要实现阶段再定。
- 锁冲突时任务是保持 `PENDING` 还是直接失败？当前倾向保持 `PENDING`。
