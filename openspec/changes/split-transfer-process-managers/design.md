## Context

当前 `TaskProcessManager` 是四类任务的统一入口，`ProcessDefinitionRegistry` 把 BURN/SCAN/MIGRATE 映射到同一个 `TransferProcessDefinition`，执行阶段再用 `TransferProcessAction.EXECUTE` 调用 `TransferProcessActions.execute`，后者按 `TaskType` 分支到 `startBurn/startScan/startMigrate`。

结果是三类业务共享同一套状态、动作枚举和事件处理，任何一类的特殊行为都要在共享类里加分支。需要拆成独立 Process Manager，同时保留现有的持久化、取消、超时、重试、终态收敛和查询能力。

## Goals / Non-Goals

**Goals:**

- BURN、SCAN、MIGRATE 各自拥有独立 PM、流程定义、状态枚举、动作枚举和动作实现。
- MOVE 保留为独立 `MoveProcessManager`，不参与 transfer 共享。
- `TaskDispatcher` 按 `TaskType` 直接路由到对应 PM，不再经过共享 registry。
- 每个 PM 只推进自己的 `process_instance`，公共事件按 `definitionKey` 过滤。
- 保持取消、超时、重试、恢复、终态收敛和查询接口不变。

**Non-Goals:**

- 不改变设备动作顺序、领域事件、HTTP API 或前端协议。
- 不引入新的流程引擎或第二套事件总线。
- 不改变 `TaskController` 的请求模型。
- 不把四类 PM 合并回一个“类型分发器”；共享代码仅限 `ProcessManager` 基类和机械步骤 helper。

## Decisions

### 决策 1：四个具体 PM，各自持有单一定义

- `MoveProcessManager`（MOVE）复用现有 `MoveProcessDefinition` / `MoveProcessActions`。
- `BurnProcessManager` 持有 `BurnProcessDefinition` / `BurnProcessActions`。
- `ScanProcessManager` 持有 `ScanProcessDefinition` / `ScanProcessActions`。
- `MigrateProcessManager` 持有 `MigrateProcessDefinition` / `MigrateProcessActions`。
- 每个 PM 继承 `ProcessManager`，实现 `definitionFor`、`onProcessCompleted` 和本类型事件订阅。
- **理由**：PM 与业务类型一一对应，新增/修改一类流程不会影响其他两类。
- **备选**：继续用 `TransferProcessDefinition` + `taskType` 分支。放弃，正是本次要消除的合并处理。

### 决策 2：删除注册表和统一入口

- 删除 `ProcessDefinitionRegistry` 和 `TaskProcessManager`。
- `TaskDispatcher` 注入四个 PM，用 `TaskType` 直接选择；不再通过 definitionKey 查 registry。
- `ProcessRecovery` 注入 `List<ProcessManager>`，按 `definitionKey` 找到对应 PM；未知 key（如历史 `TRANSFER`）标记 `MANUAL_REQUIRED`。
- **理由**：PM 已经知道自己处理哪种任务，再维护一层 registry 只会增加间接性。
- **备选**：保留 registry 作为 PM 查找表。放弃，容易再次演变成“共享定义 + 分支”。

### 决策 3：公共事件按 definitionKey 过滤

- 锁、绑定、预留、转筒、盘匣、抽片、机械手等事件由所有 PM 订阅；每个 PM 在处理前检查 `process_instance.definition_key` 是否等于自己的 key，不是自己的直接忽略。
- 执行类事件（`BurnCompleted/BurnFailed`、`ScanCompleted/ScanFailed`、`MigrationCompleted/MigrationFailed`）只由对应 PM 订阅。
- `ProcessManager.onCompleted` 增加 ownership 判断，避免其他 PM 记录“unexpected completion”日志或误推进。
- **理由**：Guava EventBus 是广播模型，不能按类型定向投递；过滤必须显式。
- **备选**：增加事件路由器。放弃，当前事件量小，四 PM 过滤更直接。

### 决策 4：动作类按类型拆分，机械步骤可共享 helper

- 三个 transfer 动作类分别实现自己的 `EXECUTE`：`startBurn` / `startScan` / `startMigrate`。
- 装载/归还的机械动作（开匣、取盘、移动、放盘、关匣等）抽取为 `TransferLoadReturnSupport` 组件，由三个动作类组合调用。
- 状态枚举、动作枚举、`ProcessDefinition.nextState/actionFor` 必须各自独立，不得在共享定义里按 `taskType` 分支。
- **理由**：机械步骤完全一致，复制三份会产生漂移；业务状态机和执行动作必须独立，才是真正的“不同 PM”。
- **备选**：完全复制三份动作类。放弃，维护成本高；当前共享 helper 边界清晰。

### 决策 5：历史 `TRANSFER` 流程实例转人工

- 新 PM 不再识别 `definition_key=TRANSFER`。
- 新增 `V38__retire_transfer_definition.sql`，把 `status='RUNNING'` 的 `TRANSFER` 实例置为 `MANUAL_REQUIRED` 并写入说明，避免启动恢复误用新 PM。
- 已完成/失败/取消的历史行保留原状，仅供查询。
- **理由**：无法仅凭 `definition_key` 安全判断历史实例应交给 BURN/SCAN/MIGRATE 哪个 PM；转人工最安全。

## Risks / Trade-offs

- **[四套状态机重复]** → 状态/动作枚举确实会重复，但这是隔离成本；公共机械步骤已抽 helper。
- **[公共事件被四个 PM 同时收到]** → 必须严格按 `definitionKey` 过滤，并补测试覆盖“非本类型事件不推进”。
- **[历史 TRANSFER 实例无法自动恢复]** → V38 转人工并告警；不做自动类型猜测。
- **[TaskDispatcher 依赖变多]** → 显式注入四个 PM，比 registry 更直观；用构造注入保证缺失时启动失败。
- **[恢复逻辑变复杂]** → `ProcessRecovery` 按 key 找 PM；找不到即人工，保持 fail-safe。

## Migration Plan

1. 抽取 `TransferLoadReturnSupport`，保持现有装载/归还行为。
2. 新增 BURN/SCAN/MIGRATE 的 definition/state/action/actions/PM，先与旧实现并存并补测试。
3. 将 `TaskDispatcher` 切到四个 PM；删除 `TaskProcessManager` 和 `ProcessDefinitionRegistry`。
4. 更新 `ProcessRecovery` 按 definitionKey 选择 PM；新增 V38 处理历史 `TRANSFER` 实例。
5. 删除 `TransferProcess*` 共享类，更新 `AGENTS.md`、两张 puml、测试。
6. 回滚：恢复旧 `TaskProcessManager`/`TransferProcessDefinition` 与 dispatcher 注入；V38 只影响运行中的 TRANSFER 实例，回滚前需人工确认这些实例。

## Open Questions

- `TransferLoadReturnSupport` 放在 `case/process/transfer` 还是 `case/process/support`？当前倾向 `case/process/transfer/support`。
- 四个 PM 是否统一实现一个 `TaskProcessManager` 接口用于 dispatcher 注入？当前倾向直接注入具体类型，减少抽象。
- 历史 `TRANSFER` 实例是否需要按 `context_json.taskType` 自动转换？当前决定不转换，统一人工。
