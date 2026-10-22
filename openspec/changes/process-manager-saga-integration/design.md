## Context

当前编排层有两套并存的心智模型：

- `MoveSaga`：`MovePlan` 游标 + `inFlightStep` + `@Subscribe` 事件推进，事实上已经是 Process Manager，但流程状态、动作执行、持久化、补偿全部混在一起。
- `AbstractTransferSaga`：`TransferStep` + 事件类型 if/else 隐式推进，状态机不可见；恢复只覆盖 MOVE。
- `CompensationPolicy`：只做统一失败扫尾（释放光驱/执行权、任务 FAILED、告警），没有"已取盘要放回、已弹片要收回"的步骤级逆向。
- `Saga<T>` 接口存在但未被使用，`MoveSaga` 也没有实现它。

本次要把职责拆开：**Process Manager 是唯一编排者（流程状态、下一步、在途动作）；补偿能力收敛为 PM 的协作者 `CompensationPolicy`**。不再保留与 PM 平级的 Saga 编排类；框架里叫 Saga 的东西，本质上就是 PM + 补偿能力。

## Goals / Non-Goals

**Goals:**

- 引入通用 Process Manager 骨架：显式状态机、动作执行协议、流程实例持久化、崩溃恢复。
- 把 MOVE 从 `MoveSaga` 迁移到 `MoveProcessManager`，保持现有动作顺序、事件与台账语义。
- 引入步骤级补偿：PM 调用 `CompensationPolicy.compensate(instance, ...)`；该策略内部维护补偿日志、逆序执行、失败转人工。
- `CompensationPolicy` 同时承担跨切面扫尾（释放执行权、任务 FAILED、告警），在逆序补偿后统一执行；不拆成第二个协作者。
- Burn/Scan/Migrate 迁移到共享 `TransferProcessManager` + `TransferProcessDefinition`，执行阶段按任务类型选择策略。

**Non-Goals:**

- **不新增与 PM 平级的 Saga 类/接口**；删除现有未使用的 `Saga<T>`。补偿只能通过 PM 持有的 `CompensationPolicy` 触发。
- 不新增 `TaskType`，不改外部 HTTP 任务 API。
- 不把领域层改造成 PM；`DiscMoveService` / `MovePlan` / `MoveStep` 仍是领域规划输入。
- 不做补偿的分布式事务/两阶段提交；补偿是本地动作 + 幂等重试。
- 不实现管理端"流程实例查看/手动重放"页面。
- 不物理删除 `saga_state` 表（迁移后停止读写，后续再下线）。

## Decisions

### 决策 1：PM 是唯一编排者，CompensationPolicy 是协作者

- **Process Manager**：唯一负责"当前状态、下一步动作、动作是否在途、流程是否结束"，并持有 `CompensationPolicy`。
- **CompensationPolicy**：只回答"某个已完成动作如何逆向"；不是独立的流程编排器，也不拥有状态机。
- PM 在动作失败时调用 `CompensationPolicy.compensate(instance)`；该调用内部先逆序补偿，再执行扫尾。
- **理由**：流程只有一个推进者，避免 PM 与 Saga 两套状态机/游标互相竞争；补偿是 PM 的一个能力，而不是与它平级的模式。
- **备选**：新增一个与 PM 平级的 `Saga` 类负责补偿编排。放弃，会出现两套流程状态，正是当前混乱的来源。

### 决策 2：显式状态机替代计划游标

- `MoveProcessDefinition` 定义 `MoveProcessState` 与转移表；`DiscMoveService` 仍负责跨聚合前置校验。
- 状态序列（LOAD）：`CREATED → LOCKED → BOUND → ROTATED → SOURCE_OPENED → PICKED → SOURCE_CLOSED → CARRIED → TRAY_EJECTED → PLACED → TRAY_RETRACTED → COMPLETED`。
- 源列已对准时，`ROTATED` 通过 guard 跳过，直接进入 `SOURCE_OPENED`。
- **理由**：状态可见、可查询、可恢复；不再依赖 `MovePlan.cursor` 这种隐式进度。
- **备选**：保留 `MovePlan` 游标。放弃，游标无法表达"动作在途/补偿中/人工"等状态。

### 决策 3：动作执行协议沿用 `inFlightAction`

- 执行动作前先持久化 `inFlightAction`；收到匹配完成事件后清空并转移。
- 同步异常 → 直接进入补偿；不匹配事件 → 告警并忽略。
- **理由**：这是崩溃恢复能判断"动作是否已发生"的唯一可靠依据，现有 `inFlightStep` 已验证。
- **备选**：只靠状态恢复。放弃，无法区分"动作未执行"与"动作已执行但事件丢失"。

### 决策 4：CompensationPolicy：补偿日志 + 注册表

- `CompensationPolicy` 是 PM 的一个协作者（不是平级编排器），内部持有 `CompensationRegistry` 与补偿执行逻辑。
- `ProcessInstance.compensationLog` 记录已完成的可补偿动作（动作名 + 必要上下文 + 时间）。
- `CompensationRegistry` 按动作名查找 `CompensationAction`；PM 只调用 `CompensationPolicy`，不硬编码逆向逻辑。
- 失败时按 LIFO 逆序执行；每个补偿必须幂等，已恢复则跳过。
- **理由**：只有真正产生物理副作用的步骤才需要补偿；纯定位/锁动作不应污染补偿链。
- **备选**：全局 `CompensationPolicy` 一把梭。放弃，无法处理"已取盘"这类中间状态。

### 决策 5：MOVE 的可补偿动作映射

| 已完成动作 | 补偿动作 | 说明 |
|---|---|---|
| `OPEN_SOURCE` | `CLOSE_SOURCE` | 盘匣已拉开则关闭 |
| `PICK_DISC` | `RETURN_DISC_TO_SOURCE` | 携带回源槽位、放盘、关匣 |
| `CARRY_TO_TARGET` | `CARRY_BACK_TO_SOURCE` | 机械手退回源侧 |
| `EJECT_TRAY` | `RETRACT_TRAY` | 收回抽片 |
| `PLACE_DISC` | `RECOVER_DISC_FROM_DRIVE` | 能确认则取回；不确定则标记异常 |
| `ROTATE_TO_SOURCE` / `ACQUIRE_LOCK` / `CLOSE_SOURCE` | 无 | 纯定位/锁/已闭合，无需逆向 |

`PLACE_DISC` 的补偿风险最高：若无法确认盘在光驱内，按 `DiscStatus.ABNORMAL` 处理并转 `MANUAL_REQUIRED`，不盲目重试。

### 决策 6：持久化使用独立 `process_instance` 表

- 新增 `V34__process_instance.sql`：`process_id`、`definition_key`、`current_state`、`in_flight_action`、`status`、`context_json`、`compensation_log_json`、`retry_count`、`last_error`、`update_time`。
- `saga_state` 继续服务 Burn/Scan/Migrate；MOVE 不再写 `saga_state`。
- 启动时 `saga_state` 中遗留的 RUNNING MOVE 行 → `MANUAL_REQUIRED`（不做在线迁移）。
- **理由**：PM 的通用字段与旧 Saga 的计划列语义不同；新表避免把 `plan_steps` 等旧列硬塞进 PM。
- **备选**：复用 `saga_state` 加列。放弃，旧列会长期污染新模型。
- **后续**：Burn/Scan/Migrate 迁移完成后删除 `saga_state`。

### 决策 7：恢复入口独立

- `ProcessRecovery`（`ApplicationReadyEvent`）扫描 `process_instance` 中 RUNNING 的实例。
- `inFlightAction == null` → `resume` 从 `currentState` 继续；非空 → `MANUAL_REQUIRED`。
- **理由**：与旧 `MoveSagaRecovery` 解耦；旧恢复只处理 MOVE。
- **备选**：在 PM 内做启动扫描。放弃，启动监听属于 app 层职责。

### 决策 8：Burn/Scan/Migrate 共享 TransferProcessManager

- 状态：`CREATED → LOCKED → BOUND → RESERVED → SOURCE_ROTATED → SOURCE_OPENED → SOURCE_PICKED → SOURCE_CLOSED → CARRIED_TO_DRIVE → LOAD_TRAY_EJECTED → LOAD_PLACED → LOAD_TRAY_RETRACTED → EXECUTED → RETURN_TRAY_EJECTED → RETURN_PICKED → RETURN_TRAY_RETRACTED → HOME_ROTATED → HOME_OPENED → HOME_CARRIED → HOME_PLACED → HOME_CLOSED → COMPLETED`。
- `EXECUTE` 按 `taskType` 选择 BURN/SCAN/MIGRATE 的 `DeviceExecution` 调用与完成/失败事件。
- 装载与归还的可补偿动作共用 `TransferCompensationActions`；执行失败时补偿回收光盘。
- **理由**：三个任务只差执行阶段，共用状态机避免三份复制。
- **备选**：每个任务各建一个 PM。放弃，会产生三份几乎相同的状态机。

### 决策 9：迁移顺序

1. 先落 PM 骨架与 `process_instance`。
2. 迁移 MOVE。
3. 迁移 BURN/SCAN/MIGRATE 到 `TransferProcessManager`。
4. 删除 `AbstractTransferSaga` / `SagaState`；`saga_state` 停止读写（表暂留）。

## Risks / Trade-offs

- **[补偿动作依赖硬件，可能失败]** → 每个补偿返回结果；失败即 `MANUAL_REQUIRED`，不自动重试；告警包含未完成补偿。
- **[`PLACE_DISC` 结果不确定]** → 以"能确认才取回，否则标记 ABNORMAL"为原则，避免二次伤害。
- **[新旧表并存]** → 明确 MOVE 只写 `process_instance`；启动时把遗留 MOVE 行标记人工，避免双写。
- **[`MoveSagaTest` 依赖旧类]** → 重命名为 `MoveProcessManagerTest`，保留成功/失败/占用光驱场景，并新增状态/补偿断言。
- **[事件乱序/重复]** → `inFlightAction` 校验 + 幂等动作；重复完成事件不重复推进。
- **[PM 过度抽象]** → 只抽取状态、动作、实例、仓储四个概念；不为 Burn/Scan/Migrate 预留空实现。

## Migration Plan

1. 新增 `process` 包与 `process_instance` 迁移；不改变现有行为。
2. 实现 `MoveProcessDefinition` / `MoveProcessManager` / `CompensationPolicy` / `CompensationRegistry`；删除未使用的 `Saga<T>`。
3. `TaskDispatcher` 的 MOVE 分支切换到 `MoveProcessManager`；移除 `MoveSaga` Bean。
4. 实现 `TransferProcessDefinition` / `TransferProcessManager` / `TransferCompensationActions`；BURN/SCAN/MIGRATE 分支切换。
5. 删除 `AbstractTransferSaga` / `BurnSaga` / `ScanSaga` / `MigrateSaga` / `SagaState` / `saga_state` 读写。
6. `MoveSagaRecovery` 替换为 `ProcessRecovery`。
7. 更新测试、AGENTS 与编排图。
8. 回滚：保留旧 Saga 源码一个版本（或从 Git 恢复）；`process_instance` 表可保留不影响旧流程。

## Open Questions

- 补偿动作是否允许异步执行（例如等待硬件到位）？当前设计为同步执行、失败转人工。
- 是否需要为 PM 提供只读查询接口（当前状态/补偿日志）供运维页面使用？
- Burn/Scan/Migrate 迁移时，是否统一替换 `TransferStep` 为各自 `ProcessState`，还是先抽象一个共享的 `TransferProcessDefinition`？
- 设备离线时补偿是否应立即转人工，还是先进入 `COMPENSATING` 等待恢复？
