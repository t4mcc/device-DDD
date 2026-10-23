## Context

`split-transfer-process-managers` 已经让 BURN/SCAN/MIGRATE 各自拥有 PM、定义、状态和动作枚举，但三个 actions 类仍共用 `TransferLoadReturnSupport`。共享 helper 把装载/归还步骤集中到一处，修改任一流程的机械步骤都会影响另外两个流程，不符合“每个流程单独实现”的目标。

当前 actions 类已经分别实现 `execute()`（`startBurn`/`startScan`/`startMigrate`），需要进一步把装载、归还、锁、绑定、预留等全部步骤内联。

## Goals / Non-Goals

**Goals:**

- 删除 `TransferLoadReturnSupport`。
- `BurnProcessActions`、`ScanProcessActions`、`MigrateProcessActions` 各自包含完整的装载/执行/归还动作实现。
- 每个 actions 类只依赖仓储、`DeviceExecution`、`StateSyncPolicy`、`EventBus`，不依赖其他流程的 actions/helper。
- 修改一个流程的动作不会影响另外两个流程。

**Non-Goals:**

- 不移除 `ProcessManager` 生命周期基类（持久化、取消、超时、重试、恢复、终态收敛）。
- 不移除 `AbstractTaskProcessManager` 的通用事件订阅；它们不是业务流程步骤。
- 不改变 HTTP API、领域事件、数据库或前端协议。
- 不改变设备动作顺序。

## Decisions

### 决策 1：每个 actions 类完全自包含

- 将 `TransferLoadReturnSupport` 的 17 个机械方法分别复制到三个 actions 类。
- 每个类保留自己的私有 `device` / `drive` / `magazine` / `requirePosition` / `save` 方法。
- `BurnProcessDefinition`、`ScanProcessDefinition`、`MigrateProcessDefinition` 只依赖各自 actions。
- **理由**：流程之间没有共享业务动作，修改一个流程不会波及其他流程。
- **备选**：保留共享 helper 但只放“无业务差异”的纯工具。放弃，用户明确要求流程过程单独实现。

### 决策 2：共享范围限定为生命周期基础设施

- 保留 `ProcessManager` 的持久化、取消、超时、重试、恢复、终态收敛。
- 保留 `AbstractTaskProcessManager` 的公共事件订阅、ownership 过滤和任务完成闭环；这些是 PM 基础设施，不是某个业务动作。
- **理由**：每个流程的动作实现独立，但生命周期能力不需要复制四份；复制会引入恢复/重试语义漂移。
- **备选**：连 PM 基类也完全复制。放弃，成本高且与“业务过程独立”无关。

### 决策 3：测试直接构造各自 actions

- `TransferExecutionActionsTest` 不再 mock `TransferLoadReturnSupport`，改为用 mock 仓储/`DeviceExecution` 直接构造三个 actions。
- 各流程测试验证自己的 actions 能独立执行装载/执行/归还，不需要共享 helper。
- **理由**：测试应锁定“自包含”契约，防止后续又把动作抽回共享类。

## Risks / Trade-offs

- **[三份机械步骤重复]** → 这是流程隔离的显式成本；通过每类流程测试和固定动作顺序降低漂移风险。
- **[修改公共机械逻辑要改三处]** → 接受；若未来确实需要统一，必须通过新规格显式引入共享层，而不是悄悄抽取。
- **[私有辅助方法重复]** → 可接受，避免跨流程依赖。
- **[测试构造变复杂]** → 三个 actions 直接注入仓储和 `DeviceExecution`，测试仍可 mock。

## Migration Plan

1. 将 `TransferLoadReturnSupport` 方法复制到三个 actions 类，先保持行为一致。
2. 删除 `TransferLoadReturnSupport` 及其 import/构造依赖。
3. 更新 `TransferExecutionActionsTest` 和流程测试。
4. 运行 `.\mvnw.cmd -pl device-job-app -am clean test`。
5. 更新 `AGENTS.md` 与两张 puml，删除共享 helper 描述。
6. 回滚：恢复 `TransferLoadReturnSupport` 与三个 actions 的委托调用。

## Open Questions

- 是否需要为三个 actions 增加接口（如 `TransferProcessActions`）？当前不需要，避免再次抽象共享。
- 私有辅助方法是否要抽到纯工具类？当前不做，保持每个流程完全自包含。
