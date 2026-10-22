## 1. 统一入口与注册表

- [x] 1.1 新增 `TaskProcessManager`，上移 `MoveProcessManager` / `TransferProcessManager` 的公共驱动逻辑
- [x] 1.2 新增 `ProcessDefinitionRegistry`，按 `TaskType` 注册 `MoveProcessDefinition` 与 `TransferProcessDefinition`
- [x] 1.3 `TaskDispatcher` 只依赖 `TaskProcessManager`，移除两个 PM 字段
- [x] 1.4 `ProcessRecovery` 改为通过 `TaskProcessManager` 恢复，不再区分 MOVE/TRANSFER
- [x] 1.5 单元测试：四类任务路由、未知类型拒绝、现有动作顺序不变

## 2. 取消协议

- [x] 2.1 `ProcessStatus` 增加 `CANCELLED`；`ProcessInstance` 增加 `cancelRequested`
- [x] 2.2 `TaskProcessManager` 订阅 `TaskCancelledEvent`：边界取消；在途动作记录 `cancelRequested` 并等待完成
- [x] 2.3 `CompensationPolicy` 增加取消模式：逆序补偿 + 释放资源，但不把任务改为 FAILED
- [x] 2.4 在途动作未完成时的 watchdog 兜底转 `MANUAL_REQUIRED`
- [x] 2.5 测试：边界取消、动作中取消、取消终态不被覆盖

## 3. 超时与 watchdog

- [x] 3.1 `ProcessInstance` 增加 `lastProgressAt` / `deadline`，转移/动作完成时刷新
- [x] 3.2 `ProcessDefinition` 增加 `timeout()`；启动时计算 `deadline`
- [x] 3.3 新增 `ProcessWatchdog`（`@Scheduled`）扫描超时/无进展实例
- [x] 3.4 超时实例标记 `MANUAL_REQUIRED`（`PROCESS_TIMEOUT`）并告警
- [x] 3.5 测试：正常进展不误判、超时转人工、在途动作超时

## 4. 有界重试

- [x] 4.1 `ProcessDefinition` 增加 `maxRetries()` / `isRetryable(action)`
- [x] 4.2 `TaskProcessManager` 对可重试动作执行有界重试，超限转 `MANUAL_REQUIRED`
- [x] 4.3 只把幂等动作标记为可重试（开/关盘匣、收片、查询），物理移动默认不重试
- [x] 4.4 测试：重试成功、超限转人工、非幂等动作不重试

## 5. 只读查询

- [x] 5.1 新增 `ProcessInstanceView` 与 `ProcessQueryService`（按 taskId/deviceId）
- [x] 5.2 新增 `ProcessQueryController`：`/api/process/query`、`/api/process/query/running`
- [x] 5.3 查询返回当前状态、在途动作、补偿日志、最后错误、时间字段
- [x] 5.4 测试：运行中/终态查询、按设备查询运行实例

## 6. 持久化与文档

- [x] 6.1 新增 `V36__process_instance_lifecycle.sql`（last_progress_at/deadline/max_retries/cancel_requested）
- [x] 6.2 更新 `ProcessInstancePO` / `ProcessInstanceConverter` / `ProcessInstance`
- [x] 6.3 更新 `AGENTS.md` 与编排图：统一入口、取消/超时/重试/查询
- [x] 6.4 运行 `.\mvnw.cmd -pl device-job-app -am clean test-compile` 与 `test`
- [ ] 6.5 后端重启后验证：取消任务、超时转人工、查询接口
