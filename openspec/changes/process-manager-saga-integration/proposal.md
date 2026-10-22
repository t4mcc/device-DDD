## Why

当前 `MoveSaga` 事实上已经是一个 Process Manager：它用 `MovePlan` 游标 + `inFlightStep` 管理流程状态，但流程状态、动作执行和补偿逻辑混在同一个类里。`AbstractTransferSaga` 则用 `TransferStep` + 事件类型 switch 隐式推进，状态机不可见；`CompensationPolicy` 只做统一的失败扫尾，无法针对"已取盘 / 已弹片"等中间状态做逆向补偿。把 Process Manager 与 Saga 对立起来，是当前编排难以维护的根源。

需要明确分工：**Process Manager 负责"现在在哪、下一步做什么"；补偿策略只负责"这一步失败后如何补偿"**。两者是骨架与协作者的关系，不是二选一；框架里所谓的 Saga，本质上就是 Process Manager + 补偿能力。

## What Changes

- 新增通用 **Process Manager** 骨架（`case/process`）：`ProcessDefinition`（状态机）、`ProcessInstance`（持久化流程实例）、`ProcessAction`（可执行动作）、`ProcessManager`（唯一编排者/推进/恢复）、`ProcessRepository`（持久化端口）。
- **不新增与 Process Manager 平级的 Saga 编排类**：补偿能力复用现有 `CompensationPolicy`（内部扩展 `CompensationRegistry` + 补偿日志），由 PM 在失败时调用；现有未使用的 `Saga<T>` 接口删除。
- `MoveSaga` 迁移为 `MoveProcessManager`：用显式的 `MoveProcessState` + 转移表替代 `MovePlan` 游标；动作执行前记录 `inFlightAction`，只有匹配的完成事件才推进。
- 新增 **步骤级补偿**：`CompensationPolicy` 内部用 `CompensationRegistry` 把可补偿动作映射到 `CompensationAction`；`ProcessInstance` 维护补偿日志；PM 失败时调用 `CompensationPolicy.compensate(instance, ...)`，按逆序执行，失败则转 `MANUAL_REQUIRED`。
- `CompensationPolicy` 同时承担跨切面扫尾（释放执行权、任务 FAILED、告警）：在同一次 `compensate(...)` 调用内，先逆序补偿，再做扫尾；PM 不再单独调用第二次。
- 持久化：新增 `process_instance` 表（V34）承载 PM 状态与补偿日志；`saga_state` 继续服务尚未迁移的 Burn/Scan/Migrate。
- 启动恢复：`MoveSagaRecovery` → `ProcessRecovery`，恢复 PM 实例；`inFlightAction` 非空（动作结果未知）→ `MANUAL_REQUIRED`；遗留的 MOVE `saga_state` 行在启动时标记人工处理。
- **BREAKING**：`MoveSaga`、`BurnSaga`、`ScanSaga`、`MigrateSaga` 不再作为 Bean 存在，统一由 `MoveProcessManager` / `TransferProcessManager` 承担；`TaskDispatcher` 注入点变更。外部 HTTP/任务 API 不变。
- Burn/Scan/Migrate 也迁移到同一 PM 骨架：共用 `TransferProcessManager` + `TransferProcessDefinition`，执行阶段按任务类型选择 BURN/SCAN/MIGRATE 策略；删除 `AbstractTransferSaga`、`SagaState`、`saga_state` 读写（表暂留，仅停止使用）。

## Capabilities

### New Capabilities
- `process-manager-orchestration`: 通用流程协调器：显式状态机、动作执行与完成事件推进、流程实例持久化、崩溃恢复与人工接管。
- `step-level-compensation`: 步骤级补偿（内嵌于 PM 的 Saga 策略）：可补偿动作登记、逆序补偿日志、补偿失败转人工，以及与跨切面扫尾的边界。

### Modified Capabilities
<!-- openspec/specs/ 为空，无既有能力需要修改。 -->

## Impact

- `device-job-case`：新增 `process/` 包（PM 骨架、`MoveProcessDefinition`/`MoveProcessManager`、`TransferProcessDefinition`/`TransferProcessManager`、`CompensationPolicy`/`CompensationRegistry`）；删除 `MoveSaga`/`BurnSaga`/`ScanSaga`/`MigrateSaga`/`AbstractTransferSaga`、`SagaState`/`SagaStateStore`、未使用的 `Saga<T>`；`TaskDispatcher` 按任务类型路由到两个 PM。
- `device-job-app`：`MoveSagaRecovery` → `ProcessRecovery`；新增 Flyway `V34__process_instance.sql`；停止读写 `saga_state`。
- `device-job-infrastructure`：新增 `ProcessInstancePO`、`ProcessInstanceConverter`、`ProcessInstanceMapper/Service`、`ProcessRepositoryImpl`；删除 `SagaState*` 适配器。
- `device-job-domain`：`DiscMoveService` / `MovePlan` / `MoveStep` 继续作为规划与前置校验输入；领域层不感知 PM。
- 测试：`MoveSagaTest` → `MoveProcessManagerTest`；`EventDrivenSagaTest` → `TransferProcessManagerTest`；新增 `ProcessTransitionTest`、`CompensationLogTest`、`ProcessRecoveryTest`。
- 文档：更新 `AGENTS.md` 架构段、`docs/应用编排图.puml`、`docs/领域模型图.puml`；README 中旧的 Process Manager 描述仍视为过期，以本 change 的实现为准。
