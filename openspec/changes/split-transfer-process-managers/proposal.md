## Why

当前 `BURN/SCAN/MIGRATE` 共用一个 `TransferProcessDefinition`，执行阶段再按 `TaskType` 分支调用 `startBurn/startScan/startMigrate`。这会把三类业务塞进同一个状态机，事件订阅、失败处理和后续扩展都互相牵连。刻录、回迁、扫描应各自拥有独立的 Process Manager，避免“共享定义 + 类型分支”的合并式实现。

## What Changes

- **BREAKING** 拆除 `BURN/SCAN/MIGRATE` 共享的 `TransferProcessDefinition` / `TransferProcessActions` / `TransferProcessState` / `TransferProcessAction`。
- 新增三个独立 Process Manager：
  - `BurnProcessManager` + `BurnProcessDefinition` + `BurnProcessState` / `BurnProcessAction` / `BurnProcessActions`
  - `ScanProcessManager` + `ScanProcessDefinition` + `ScanProcessState` / `ScanProcessAction` / `ScanProcessActions`
  - `MigrateProcessManager` + `MigrateProcessDefinition` + `MigrateProcessState` / `MigrateProcessAction` / `MigrateProcessActions`
- 将现有 `TaskProcessManager` 收敛为 `MoveProcessManager`（只负责 MOVE），四类任务各自拥有独立 PM。
- 删除 `ProcessDefinitionRegistry`：每个 PM 持有自己的流程定义；`TaskDispatcher` 按 `TaskType` 直接路由到对应 PM。
- 每个 PM 只订阅自己的执行事件；锁/绑定/预留/机械动作等公共事件仍可订阅，但必须按 `definitionKey` 过滤，避免跨 PM 误推进。
- 装载/归还的机械动作可抽取共享 helper 复用，但**状态机、动作枚举、执行阶段和失败处理必须按任务类型独立**，不得再用 `switch (taskType)` 合并。
- `ProcessManager` 基类的持久化、取消、超时、重试、终态收敛和 `ProcessRecovery` 保持不变；`ProcessRecovery` 按 `definitionKey` 选择对应 PM。
- `process_instance.definition_key` 使用 `MOVE` / `BURN` / `SCAN` / `MIGRATE`，查询、watchdog、前端协议不变。

## Capabilities

### New Capabilities

- `per-task-process-managers`: 四类任务各自拥有独立 Process Manager、状态机、动作与事件订阅；类型路由不共享定义，不做执行阶段类型分支。

### Modified Capabilities

<!-- openspec/specs/ 为空，无既有主规格需要修改。 -->

## Impact

- `device-job-case`：新增 3 个 PM 及各自定义/状态/动作；`TaskProcessManager` 收敛为 `MoveProcessManager`；删除 `TransferProcess*` 与 `ProcessDefinitionRegistry`；`TaskDispatcher` 改为注入多个 PM。
- `device-job-app`：`ProcessRecovery` 按 `definitionKey` 选择 PM，不再依赖注册表。
- `device-job-trigger` / `device-job-type`：API、事件、DTO 不变；`process_instance.definition_key` 取值从 `TRANSFER` 变为 `BURN`/`SCAN`/`MIGRATE`。
- 测试：新增 BURN/SCAN/MIGRATE 各自 PM 的路由、状态推进、失败终态和恢复测试；MOVE 测试改用 `MoveProcessManager`。
- 文档：`AGENTS.md`、`docs/应用编排图.puml`、`docs/领域模型图.puml` 更新 PM 列表与路由关系。
- 数据库：无需新增表或列；历史 `TRANSFER` 流程实例需要迁移或按 `MANUAL_REQUIRED` 处理，不能继续由新 PM 推进。
