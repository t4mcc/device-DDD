## 1. 终态收敛策略

- [x] 1.1 从 `CompensationPolicy` 抽取 `TaskTerminationPolicy`，提供 `onFailure` / `onCancelled` / `onCompleted` / `onManualRequired`
- [x] 1.2 删除 `compensate` 的 LIFO 日志回放逻辑；保留任务终态标记、光驱释放、设备锁释放与失败告警，并保证重复调用幂等
- [x] 1.3 更新 `CancelTaskUseCaseImpl` 等注释与调用，改为引用 `TaskTerminationPolicy`

## 2. Process Manager 简化

- [x] 2.1 `ProcessManager` 移除 `CompensationPolicy` 依赖，改为依赖 `TaskTerminationPolicy`
- [x] 2.2 `fail` 直接将流程置为 `FAILED`，`cancelNow` 直接置为 `CANCELLED`，删除 `COMPENSATING` 中间态
- [x] 2.3 删除 `ProcessTermination` 枚举，清理所有引用
- [x] 2.4 `ProcessInstance` 删除 `compensationLog`；`ProcessDefinition` 删除 `isCompensable`
- [x] 2.5 `MoveProcessDefinition` / `TransferProcessDefinition` 删除 `COMPENSABLE` 集合；`TaskProcessManager` 启动校验失败改走 `TaskTerminationPolicy.onFailure`
- [x] 2.6 `markManualRequired` 保留 `MANUAL_REQUIRED`，但仅执行终态收敛，不调用补偿回放

## 3. 删除补偿类与 Saga 遗留

- [x] 3.1 删除 `CompensationAction`、`CompensationEntry`、`CompensationRegistry`、`CompensationResult`
- [x] 3.2 删除 `MoveCompensationActions`、`MoveCompensationRegistrar`、`TransferCompensationActions`、`TransferCompensationRegistrar`
- [x] 3.3 将 `TaskDispatcher` 从 `org.dxy.cases.saga` 迁到 `org.dxy.cases.dispatch`，更新引用与测试
- [x] 3.4 删除空的 `device-job-case/src/main/java/org/dxy/cases/saga` 目录，确认全局无 `saga` 包引用

## 4. 持久化与查询接口

- [x] 4.1 `ProcessInstancePO` 删除 `compensationLogJson`；`ProcessInstanceConverter` 删除补偿日志读写与 JSON 类型
- [x] 4.2 `ProcessInstanceView` 删除 `compensationLog`；`ProcessQueryService` 删除映射；删除 `CompensationEntryView`
- [x] 4.3 新增 `V37__drop_compensation_log.sql`，删除 `process_instance.compensation_log_json`；确认 Flyway 启动通过

## 5. 测试改造

- [x] 5.1 `ProcessManagerLifecycleTest` 改为验证失败/取消直接终态与 `TaskTerminationPolicy` 调用，删除 `compensate` mock
- [x] 5.2 `ProcessManagerResumeTest` / `TaskProcessManagerRoutingTest` 更新构造参数与 `MANUAL_REQUIRED` 断言
- [x] 5.3 `MoveProcessManagerTest` / `TransferProcessManagerTest` 删除补偿注册与 LIFO 断言，保留成功路径、失败终态、资源释放断言
- [x] 5.4 `ProcessQueryServiceTest` 删除 `compensationLog` 断言，验证查询响应不再包含该字段
- [x] 5.5 新增/保留失败场景测试：动作异常、领域失败事件、取消、光驱有盘/无盘、watchdog 超时

## 6. 文档与验证

- [x] 6.1 更新 `AGENTS.md`：删除补偿/`COMPENSATING`/`case/saga` 描述，说明失败/取消只做终态收敛
- [x] 6.2 更新 `docs/应用编排图.puml`、`docs/领域模型图.puml`：移除 Saga/补偿动作与补偿日志
- [x] 6.3 运行 `.\mvnw.cmd -pl device-job-app -am clean test`，确认全绿
- [ ] 6.4 启动 dev（8081）验证：正常刻录/扫描/回迁/移动、动作失败直接 FAILED、取消直接 CANCELLED、`/api/process/query` 无 `compensationLog`
