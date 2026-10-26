## Why

当前系统把任务分成两类：`MOVE` 和六个设备动作走直接处理器，`BURN` / `SCAN` / `MIGRATE` 走独立 Process Manager。任务模型本身已经是统一 `Task`，但调度入口、执行器、状态存储和恢复逻辑仍按“单步任务 / 流程任务”分裂，导致同一类状态机和资源锁语义出现多套实现。

用户要求不再区分任务类别，所有任务都作为 `Task` 逐个调度。

## What Changes

- 新增统一 `TaskScheduler`：按宿主设备逐个领取 `PENDING` 任务，标记 `RUNNING`，获取整机锁，调用对应 `TaskExecutor`。
- 所有 `TaskType` 使用同一个执行器契约 `TaskExecutor`：
  - `supports(TaskType)` / `execute(Task)`
  - BURN / SCAN / MIGRATE / MOVE / 六个设备动作都是执行器，不再区分“直接任务”和“流程任务”。
- 删除 `TaskDispatcher` 中的任务类别分叉和 `DeviceActionTaskHandler` 特殊入口；调度器通过执行器注册表选择执行器。
- 多步骤执行仍是执行器内部实现，不作为第二套任务模型；`ProcessManager` 不再承担任务级调度，执行状态收敛为任务执行状态。
- 统一任务生命周期：`PENDING → RUNNING → SUCCESS / FAILED / CANCELLED`；整机锁、超时、恢复都按 Task 维度处理。
- **BREAKING** 内部架构：删除按任务类别分叉的调度入口和单独设备动作处理器；HTTP、领域事件字段、读模型列和前端协议保持不变。
- HTTP 任务创建不区分类别；后续调度由统一调度器逐个执行。

## Capabilities

### New Capabilities

- `unified-task-scheduling`: 所有 `TaskType` 共用一个任务调度器、执行器契约、整机锁和任务生命周期。

### Modified Capabilities

<!-- openspec/specs/ 当前为空，无既有主规格需要修改。 -->

## Impact

- `device-job-case`：新增 `TaskScheduler` / `TaskExecutor` / `TaskExecutorRegistry`；重构调度、MOVE、单步动作和三个 Process Manager 的任务入口。
- `device-job-domain`：任务执行状态可能从 `ProcessInstance` 收敛为 Task 维度；`Task` 保持统一模型。
- `device-job-infrastructure`：任务查询/恢复、执行状态持久化和读模型需要适配统一调度。
- `device-job-app`：启动恢复和 Watchdog 改为按 Task 处理。
- `device-job-trigger`：接口不变，创建后统一进入调度器。
- `device-job-ui`：协议不变。
- 测试：按当前约定暂不修改测试，后续再补统一调度、执行器路由和恢复测试。
