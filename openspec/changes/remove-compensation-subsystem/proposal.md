## Why

当前流程编排把大量复杂度放在 Saga 式逆序补偿上：每个动作要登记补偿日志，失败/取消时按 LIFO 回放关闭盘匣、送回源槽位、收回抽片、光驱取回等动作。对现阶段的业务流程验证来说，这套机制实现成本高、分支多，且容易与主流程状态机互相干扰。先移除逆序补偿，改为“业务流程优先 + 终态收敛”，可以更快把刻录/扫描/回迁/移动主链路跑通。

## What Changes

- **BREAKING** 删除逆序补偿子系统：`CompensationPolicy`、`CompensationRegistry`、`CompensationAction`、`CompensationEntry`、`CompensationResult`、`ProcessTermination`，以及 MOVE/Transfer 的补偿动作与注册器。
- 删除 `ProcessInstance.compensationLog`、`ProcessStatus.COMPENSATING`、`ProcessDefinition.isCompensable` 及相关持久化字段/查询视图字段。
- 失败/取消不再回放反向动作，直接进入 `FAILED` / `CANCELLED`；保留最小终态收敛：标记任务终态、释放光驱与设备执行权、发送失败告警。光驱内仍有盘时标记光盘异常暂态，等待人工处理。
- 删除 `case/saga` 包：`TaskDispatcher` 迁到 `case/dispatch`，消除遗留的 Saga 命名；不再保留空的 `saga` 目录。
- `ProcessManager` 不再依赖补偿协作者，失败/取消路径简化为直接收敛；`TaskProcessManager` 的启动校验失败同样走简单失败处理。
- 数据库新增迁移删除 `process_instance.compensation_log_json`；`/api/process/query` 响应移除 `compensationLog` 字段（**BREAKING**）。
- 保留取消、超时、重试、恢复和 `MANUAL_REQUIRED` 机制；本次只移除“失败后自动反向恢复”的能力。

## Capabilities

### New Capabilities

- `process-termination`: 流程失败/取消/人工终态的收敛规则：不执行逆序补偿，只做任务终态标记、资源释放与告警，避免设备和任务悬挂。

### Modified Capabilities

<!-- openspec/specs/ 为空，无既有主规格需要修改。 -->

## Impact

- `device-job-case`：删除补偿策略/注册表/动作/日志；`ProcessManager`、`TaskProcessManager`、MOVE/Transfer 流程定义简化；`TaskDispatcher` 迁出 `saga` 包。
- `device-job-type`：删除 `CompensationEntryView`，`ProcessInstanceView` 移除 `compensationLog`，`ProcessInstancePO` 移除 `compensationLogJson`。
- `device-job-infrastructure`：`ProcessInstanceConverter` 移除补偿日志序列化。
- `device-job-app`：新增 Flyway 迁移删除 `compensation_log_json` 列。
- 测试：重写流程生命周期、恢复、查询与 MOVE/Transfer 流程测试，改为验证终态收敛而不是补偿回放。
- 文档：`AGENTS.md` 与 `docs/应用编排图.puml`、`docs/领域模型图.puml` 删除补偿/Saga 描述，改为“业务流程 + 终态收敛”。
- 不回滚现有数据库数据；历史 `compensation_log_json` 列删除后不可恢复。
