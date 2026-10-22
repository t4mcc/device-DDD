## Context

当前 `TaskProcessManager` 已经是唯一流程编排者，但失败/取消路径仍依赖 Saga 式逆序补偿：

- 每个可补偿动作完成后写入 `ProcessInstance.compensationLog`；
- 失败/取消时 `CompensationPolicy` 按 LIFO 回放关闭盘匣、送回源槽位、收回抽片、光驱取回等动作；
- `ProcessStatus` 有 `COMPENSATING`，查询视图和 `process_instance` 表也暴露补偿日志。

这条路径分支多、实现成本高，且与主业务流程的状态机耦合。当前目标是先跑通业务流程，因此删除逆序补偿，只保留“任务失败/取消后的终态收敛”。

## Goals / Non-Goals

**Goals:**

- 删除 Saga 式逆序补偿：补偿日志、补偿动作、注册器、补偿状态和 LIFO 回放。
- 失败/取消直接进入 `FAILED` / `CANCELLED`，不再尝试把光盘/机械手恢复到动作前位置。
- 保留最小终态收敛：标记任务终态、释放光驱与设备执行权、发送失败告警；光驱内仍有盘时标记光盘异常暂态。
- 删除 `case/saga` 遗留包名，`TaskDispatcher` 迁到 `case/dispatch`。
- 同步删除数据库、查询视图和文档中的补偿字段/描述。

**Non-Goals:**

- 不移除取消、超时、重试、启动恢复、`MANUAL_REQUIRED`。
- 不移除 `AlarmService`、设备锁、光驱释放等基础资源管理。
- 不实现失败后的自动物理回退；异常现场由操作员处理。
- 不改变正常成功路径的动作顺序和领域事件。

## Decisions

### 决策 1：用“终态收敛”替代“逆序补偿”

- 新增 `TaskTerminationPolicy`，从现有 `CompensationPolicy` 抽取终态职责：
  - `onFailure(taskId, driveId, code, reason)`：任务置 `FAILED`，释放光驱/设备锁，发失败告警。
  - `onCancelled(taskId, driveId, reason)`：释放光驱/设备锁，任务保持 `CANCELLED`，不发失败告警。
  - `onCompleted(taskId)`：仅幂等释放设备锁。
  - `onManualRequired(...)`：标记 `MANUAL_REQUIRED` 并做同样资源收敛。
- 光驱释放保持现有分阶段策略：无盘直接 `forceRelease`；有盘则标记光盘异常暂态，保留 `currentDiscId` 等待人工处理。
- **理由**：终态收敛保证任务和设备不悬挂，但不引入反向动作状态机；这是当前业务验证阶段的最小闭环。
- **备选**：保留补偿但只关闭部分动作。放弃，仍需维护补偿日志和动作注册，复杂度没有实质下降。

### 决策 2：失败/取消不再经过 `COMPENSATING`

- `ProcessStatus` 移除 `COMPENSATING`；`ProcessManager.fail` 直接置 `FAILED`，`cancelNow` 直接置 `CANCELLED`。
- 删除 `ProcessTermination` 枚举；不再区分“失败补偿”和“取消补偿”。
- `markManualRequired` 仍保留：启动恢复遇到 `inFlightAction`、watchdog 超时、流程动作结果未知时进入该状态。
- **理由**：没有逆序补偿后，中间补偿态没有意义；直接终态更易理解和查询。

### 决策 3：删除补偿日志及持久化/查询字段

- `ProcessInstance` 删除 `compensationLog`；`ProcessDefinition` 删除 `isCompensable`，MOVE/Transfer 定义删除 `COMPENSABLE` 集合。
- `ProcessInstancePO` 删除 `compensationLogJson`；`ProcessInstanceConverter` 删除序列化/反序列化。
- `ProcessInstanceView` 删除 `compensationLog`；删除 `CompensationEntryView`。
- 新增 Flyway 迁移 `V37__drop_compensation_log.sql`，删除 `process_instance.compensation_log_json`。
- **理由**：字段一旦不再产生，保留会造成“仍有补偿能力”的误解；查询接口也应反映真实模型。
- **BREAKING**：`/api/process/query` 响应移除 `compensationLog`；历史列删除不可恢复，需先备份。

### 决策 4：`TaskDispatcher` 迁出 `saga` 包

- 将 `org.dxy.cases.saga.TaskDispatcher` 移到 `org.dxy.cases.dispatch.TaskDispatcher`，更新引用与测试。
- 删除空的 `case/saga` 目录；不再保留 Saga 命名。
- **理由**：当前没有 Saga 类，包名只会误导后续维护者。

### 决策 5：测试改为验证终态而非补偿

- `ProcessManagerLifecycleTest`：失败/取消断言状态、资源释放调用，不再 mock `compensate`。
- `ProcessManagerResumeTest`：`MANUAL_REQUIRED` 断言终态收敛。
- `MoveProcessManagerTest` / `TransferProcessManagerTest`：删除补偿注册与 LIFO 断言，保留主流程成功和失败终态。
- `ProcessQueryServiceTest`：删除补偿日志断言。
- **理由**：测试应锁定新契约，避免保留已删除行为的测试辅助代码。

## Risks / Trade-offs

- **[物理现场可能停在中间状态]** → 失败后不做反向动作，可能停在机械手携盘、盘匣打开、光驱抽片等状态；通过告警、任务失败和 `MANUAL_REQUIRED` 提示人工处理。
- **[光驱/锁未释放导致后续任务阻塞]** → 终态收敛必须覆盖失败、取消、完成、人工四条路径，并保持幂等。
- **[删除 DB 列不可逆]** → 迁移前备份 `process_instance`；若需回滚代码，旧版本不再依赖该列即可启动。
- **[查询接口字段移除]** → 前端当前未使用 `compensationLog`；若外部消费者使用，需要同步升级。
- **[丢失失败现场诊断信息]** → 保留 `lastError`、任务 `errorCode/errorReason` 和告警，不保留逐动作补偿日志。

## Migration Plan

1. 从 `CompensationPolicy` 抽出 `TaskTerminationPolicy`，先让失败/取消路径使用它，保持行为等价（不做逆序回放）。
2. 简化 `ProcessManager`、`TaskProcessManager`、`ProcessInstance`、`ProcessStatus`、`ProcessDefinition` 及 MOVE/Transfer 定义。
3. 删除补偿类与测试辅助代码；迁移 `TaskDispatcher` 包名。
4. 新增 `V37` 删除 `compensation_log_json`；更新 PO/Converter/View/Query。
5. 更新测试、`AGENTS.md`、两张 puml 图，运行 `.\mvnw.cmd -pl device-job-app -am clean test`。
6. 回滚：恢复旧代码版本即可；数据库列需从备份恢复，或接受该列保持删除状态（旧代码不读取它）。

## Open Questions

- 失败后是否需要自动执行“关闭盘匣”等无风险收尾动作？当前决定完全不自动反向，统一人工处理。
- `MANUAL_REQUIRED` 是否需要在 UI 提供一键恢复入口？本次只保留状态和告警。
- 是否需要保留历史补偿日志的只读归档表？当前决定直接删除列，不做归档。
