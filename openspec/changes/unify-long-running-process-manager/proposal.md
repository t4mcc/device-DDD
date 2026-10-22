## Why

刻录、回迁、扫描、单纯移动都是**长流程**：一次任务要跨预备、装载、执行、归还多个阶段，期间可能经历重启、取消、硬件超时或人工介入。当前虽然已经引入 Process Manager，但仍是两个平级实现（`MoveProcessManager` / `TransferProcessManager`），由 `TaskDispatcher` 硬编码路由；PM 只覆盖“启动/推进/恢复”，没有取消、超时、重试与统一查询，`ProcessInstance.retryCount` 也尚未使用。

新增任务类型或调整生命周期时，需要同时改 dispatcher 和 PM，长流程的边界行为（取消、卡死、重试）也没有统一语义。

## What Changes

- 新增 **`TaskProcessManager`**：四类业务共用的唯一入口，按 `TaskType` 从 `ProcessDefinitionRegistry` 取流程定义；`TaskDispatcher` 不再持有两个 PM。
- `MoveProcessDefinition` / `TransferProcessDefinition` 保留，作为可注册的流程定义；`MoveProcessManager` / `TransferProcessManager` 的公共驱动逻辑收敛到 `TaskProcessManager`。
- 新增 **取消协议**：`TaskCancelledEvent` 到达后，PM 在动作边界停止；补偿按逆序执行，但任务终态保持 `CANCELLED`，不被补偿覆盖为 `FAILED`。
- 新增 **超时/卡死检测**：`ProcessInstance` 记录 `lastProgressAt` / `deadline`；watchdog 扫描长时间无进展的实例，标记 `MANUAL_REQUIRED`（或 `TIMEOUT`）并告警。
- 新增 **有界重试**：定义级 `maxRetries`，只对幂等动作重试；超限转 `MANUAL_REQUIRED`，不无限重放。
- 新增 **流程实例只读查询**：按任务/设备查询当前状态、在途动作、补偿日志与最后错误，供运维页面/接口使用。
- **BREAKING**：`TaskDispatcher` 只依赖 `TaskProcessManager`；`MoveProcessManager` / `TransferProcessManager` 不再作为独立入口。
- `CompensationPolicy` 仍是唯一补偿协作者；本 change 不引入平级 Saga 类。

## Capabilities

### New Capabilities
- `unified-task-process-manager`: 四类长流程任务的统一 Process Manager 入口与流程定义注册表，按 `TaskType` 路由，避免 dispatcher 硬编码。
- `long-running-process-lifecycle`: 长流程生命周期：取消、超时/卡死检测、有界重试、恢复与只读查询。

### Modified Capabilities
<!-- openspec/specs/ 为空，无既有能力需要修改。 -->

## Impact

- `device-job-case`：新增 `process/TaskProcessManager`、`ProcessDefinitionRegistry`；`MoveProcessDefinition` / `TransferProcessDefinition` 注册；`TaskDispatcher` 改为单一入口；`ProcessManager` 增加取消/超时/重试钩子。
- `device-job-app`：新增 `ProcessWatchdog`（定时扫描超时实例）；`ProcessRecovery` 适配统一入口。
- `device-job-infrastructure`：`process_instance` 增加 `last_progress_at` / `deadline` / `max_retries` / `cancel_requested`（V36）；新增流程查询服务/接口。
- `device-job-trigger`：新增只读流程查询接口（按 taskId/deviceId）。
- `device-job-type`：新增流程实例查询 VO。
- 测试：统一路由、取消、超时、重试、恢复、查询。
- 不改变外部任务创建/取消 API；不引入新的 Saga 类。
