## Context

四类任务（BURN/SCAN/MIGRATE/MOVE）都是长流程，当前已由 `ProcessManager` 驱动，但仍是两个平级实现：

- `TaskDispatcher` 持有 `MoveProcessManager` 与 `TransferProcessManager`，新增类型要改 dispatcher。
- `ProcessManager` 只覆盖 start/advance/resume；没有取消、超时、重试与统一查询。
- `TaskCancelledEvent` 只触发 `CompensationPolicy` 的资源释放，PM 实例仍停在 RUNNING，后续动作可能继续。
- `ProcessInstance.retryCount` 未使用；动作卡死时没有 watchdog。
- `process_instance` 只有状态与最后错误，缺少“最近进展/截止时间/取消标记”。

本 change 把四类长流程收敛到一个统一入口，并补齐长流程生命周期。

## Goals / Non-Goals

**Goals:**

- 一个 `TaskProcessManager` + `ProcessDefinitionRegistry`，按 `TaskType` 路由；dispatcher 不再持有多个 PM。
- 取消：动作边界停止、在途动作等待/转人工、取消终态不被补偿覆盖。
- 超时/卡死：`lastProgressAt` / `deadline` + watchdog，超时转人工并告警。
- 有界重试：`maxRetries` + 只重试幂等动作，超限转人工。
- 只读查询：按 taskId/deviceId 查看流程状态、在途动作、补偿日志、最后错误。
- 保持现有成功/失败/补偿/恢复语义。

**Non-Goals:**

- 不新增 Saga 类；`CompensationPolicy` 仍是唯一补偿协作者。
- 不改变任务创建/取消 HTTP API 的请求格式。
- 不实现完整流程历史/事件溯源（只保留当前实例 + 补偿日志）。
- 不实现自动“取消硬件动作”；取消只在安全边界生效。
- 不做多实例分布式调度/抢占（当前单实例部署）。

## Decisions

### 决策 1：统一入口 + 定义注册表

- `TaskProcessManager` 是唯一入口；`TaskDispatcher` 只调用它。
- `ProcessDefinitionRegistry` 维护 `TaskType → ProcessDefinition`；MOVE 用 `MoveProcessDefinition`，BURN/SCAN/MIGRATE 用 `TransferProcessDefinition`。
- `MoveProcessManager` / `TransferProcessManager` 的公共驱动逻辑上移到 `TaskProcessManager`，不再作为独立入口 Bean。
- **理由**：新增任务类型只需注册定义，避免 dispatcher 与多个 PM 的硬编码。
- **备选**：保留两个 PM，再抽一个 dispatcher 门面。放弃，仍有两套生命周期实现。

### 决策 2：取消协议

- 新增 `ProcessStatus.CANCELLED` 与 `ProcessInstance.cancelRequested`。
- `TaskCancelledEvent` 到达时：
  - `inFlightAction == null` → 直接进入取消补偿；
  - `inFlightAction != null` → 记录 `cancelRequested=true`，等待完成事件；完成后不再推进，进入取消补偿；
  - 长时间不完成 → watchdog 转 `MANUAL_REQUIRED`。
- `CompensationPolicy.compensate(instance, CANCELLATION)` 只执行逆向动作与资源释放，**不**把任务改为 FAILED；任务保持 `CANCELLED`。
- **理由**：取消是长流程的常态，必须与失败区分；在途动作不能“半路拔电”。
- **备选**：取消时立即强制补偿。放弃，可能对正在执行的动作造成二次伤害。

### 决策 3：超时/卡死 watchdog

- `ProcessInstance` 增加 `lastProgressAt`、`deadline`。
- 每次状态转移/动作完成刷新 `lastProgressAt`；启动时按定义 `timeout` 计算 `deadline`。
- `ProcessWatchdog` 定时扫描 RUNNING 实例：`now > deadline` 或 `lastProgressAt` 长时间未更新 → `MANUAL_REQUIRED`（原因 `PROCESS_TIMEOUT`），发告警。
- **理由**：长流程不能无限等待；转人工比自动重放安全。
- **备选**：用数据库锁/心跳表。放弃，当前单实例，内存 + 定时扫描足够。

### 决策 4：有界重试

- `ProcessDefinition` 增加 `maxRetries()` 与 `isRetryable(action)`。
- `ProcessManager` 捕获动作异常：可重试且 `retryCount < maxRetries` → 增加计数并重试；否则进入补偿/人工。
- 只把幂等动作（开/关盘匣、查询、收片）标记为可重试；取盘/放盘/移动默认不自动重试。
- **理由**：避免重复物理动作造成掉盘/卡盘。
- **备选**：所有动作统一重试。放弃，非幂等动作会破坏现场。

### 决策 5：流程实例只读查询

- 新增 `ProcessQueryService`（application）+ `ProcessQueryController`（trigger）：
  - `POST /api/process/query` `{ taskId }`；
  - `POST /api/process/query/running` `{ deviceId }`。
- 返回 `ProcessInstanceView`：taskId、definitionKey、currentState、status、inFlightAction、lastError、compensationLog、lastProgressAt、updateTime。
- 只读，不提供手动推进/重放（避免绕过 PM）。
- **理由**：长流程必须可观测，但手动重放风险高，先只读。

### 决策 6：持久化

- `V36__process_instance_lifecycle.sql` 增加：
  - `last_progress_at DATETIME`、
  - `deadline DATETIME`、
  - `max_retries INT`、
  - `cancel_requested TINYINT(1)`。
- `ProcessInstance` / `ProcessInstancePO` / Converter 同步。
- **理由**：取消/超时/重试都需要持久化，重启后才能继续判断。

### 决策 7：补偿语义

- `CompensationPolicy.compensate(instance, Termination)`：
  - `FAILURE`：现有行为（补偿 + 任务 FAILED + 释放 + 告警）；
  - `CANCELLATION`：补偿 + 释放执行权/光驱 + 任务保持 CANCELLED，不发 `TASK_FAILED` 告警。
- **理由**：取消不是失败，不能污染失败统计。

## Risks / Trade-offs

- **[取消与在途动作竞态]** → 只设 `cancelRequested`，等待完成事件；watchdog 兜底转人工。
- **[watchdog 误判]** → 超时阈值按定义配置，且只转人工、不自动终止。
- **[重试放大硬件风险]** → 只允许幂等动作重试，默认不重试物理移动。
- **[查询泄露敏感信息]** → 只返回流程状态，不含硬件凭据。
- **[统一入口成为单点]** → 单实例部署可接受；多实例时需要分布式锁/分区，后续再做。

## Migration Plan

1. 新增 `TaskProcessManager` 与 `ProcessDefinitionRegistry`，现有两个 PM 逻辑上移。
2. `TaskDispatcher` 改为只依赖 `TaskProcessManager`。
3. 增加取消协议与 `ProcessStatus.CANCELLED`；`CompensationPolicy` 增加取消模式。
4. 增加 `lastProgressAt`/`deadline`/`maxRetries`/`cancelRequested` 与 V36。
5. 增加 watchdog 与只读查询接口。
6. 更新测试、AGENTS 与编排图。
7. 回滚：保留 `MoveProcessManager`/`TransferProcessManager` 入口 Bean 一个版本，切换 dispatcher 即可回退；V36 新列可为空，不影响旧逻辑。

## Open Questions

- 超时阈值按任务类型配置，还是统一默认值 + 覆盖？
- 取消时是否允许“强制终止”硬件动作？当前不允许。
- 查询接口是否需要分页/历史记录？当前只返回当前实例。
- 多实例部署时 watchdog 是否需要分布式锁？
