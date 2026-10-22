## 1. Process Manager 骨架

- [x] 1.1 在 `device-job-case` 新增 `process/` 包，定义 `ProcessState`、`ProcessAction`、`ProcessStatus`、`ProcessContext`
- [x] 1.2 定义 `ProcessInstance`（processId、definitionKey、currentState、inFlightAction、status、context、compensationLog、retryCount、lastError）
- [x] 1.3 定义 `ProcessDefinition` 与转移表：`initial()`、`next(state, event)`、`actionFor(state)`、`guard(state, context)`
- [x] 1.4 实现 `ProcessManager` 驱动：`start`、`onEvent`、`resume`、`fail`、`markManualRequired`
- [x] 1.5 实现动作执行协议：动作前写穿 `inFlightAction`，匹配完成事件才推进，不匹配事件告警忽略
- [x] 1.6 定义 `ProcessRepository` 端口与 `ProcessStateStore`（内存缓存 + 写穿）
- [x] 1.7 单元测试：状态转移、在途动作校验、重复/乱序事件
- [x] 1.8 `ProcessManager` 持有 `CompensationPolicy`，失败时调用 `compensate(...)`；不引入平级 Saga 类/状态机

## 2. MOVE 迁移

- [x] 2.1 定义 `MoveProcessState`（CREATED/LOCKED/BOUND/ROTATED/SOURCE_OPENED/PICKED/SOURCE_CLOSED/CARRIED/TRAY_EJECTED/PLACED/TRAY_RETRACTED/COMPLETED/FAILED/MANUAL_REQUIRED）
- [x] 2.2 定义 `MoveProcessAction`（ACQUIRE_LOCK/BIND_DISC/ROTATE_TO_SOURCE/OPEN_SOURCE/PICK_DISC/CLOSE_SOURCE/CARRY_TO_TARGET/EJECT_TRAY/PLACE_DISC/RETRACT_TRAY/COMPLETE）
- [x] 2.3 实现 `MoveProcessDefinition`：状态转移、源列已对准时跳过 ROTATED、目标光驱/源盘前置校验
- [x] 2.4 实现 `MoveProcessManager`，复用 `DiscMoveService` 做跨聚合校验，迁移 `MoveSaga` 的领域行为与台账同步
- [x] 2.5 `TaskDispatcher` 的 MOVE 分支改为启动 `MoveProcessManager`
- [x] 2.6 移除 `MoveSaga` Bean，并删除未使用的 `Saga<T>` 接口（不保留平级 Saga 编排类）
- [x] 2.7 测试：LOAD 成功、源列已对准、目标光驱占用、动作失败

## 3. 步骤级补偿

- [x] 3.1 扩展现有 `CompensationPolicy`：新增步骤级补偿入口，并定义 `CompensationAction`、`CompensationRegistry`、`CompensationEntry`、`CompensationResult`
- [x] 3.2 `ProcessInstance` 增加补偿日志；可补偿动作成功后追加，纯定位/锁动作不追加
- [x] 3.3 在 `CompensationPolicy` 内实现 LIFO 逆序执行、幂等跳过、失败汇总
- [x] 3.4 实现 MOVE 补偿动作：关闭盘匣、送回源槽位、机械手退回、收回抽片、光驱取回/标记异常
- [x] 3.5 补偿失败转 `MANUAL_REQUIRED`；`CompensationPolicy` 在逆序补偿后执行释放执行权/任务 FAILED/告警
- [x] 3.6 测试：取盘后失败回源、弹片后失败收片、放盘不确定转人工、补偿失败转人工

## 4. 持久化与恢复

- [x] 4.1 新增 Flyway `V34__process_instance.sql`（process_id/definition_key/current_state/in_flight_action/status/context_json/compensation_log_json/retry_count/last_error/update_time）
- [x] 4.2 新增 `ProcessInstancePO`、`ProcessInstanceConverter`、`ProcessInstanceMapper/Service`、`ProcessRepositoryImpl`
- [x] 4.3 实现 `ProcessStateStore` 写穿与 `findRunning`
- [x] 4.4 `MoveSagaRecovery` 替换为 `ProcessRecovery`：停在状态边界恢复，`inFlightAction` 非空转人工
- [x] 4.5 启动时把 `saga_state` 中遗留 RUNNING MOVE 行标记 `MANUAL_REQUIRED`（迁移后 `saga_state` 停用）
- [x] 4.6 测试：状态边界恢复、动作中崩溃转人工、遗留 MOVE 行处理

## 5. 文档与验证

- [x] 5.1 更新 `AGENTS.md` 架构段：PM 是唯一编排者，`CompensationPolicy` 是它的补偿协作者；框架中的 Saga = PM + 补偿能力；所有任务已迁移
- [x] 5.2 更新 `docs/应用编排图.puml` 与 `docs/领域模型图.puml`（MoveProcessManager / TransferProcessManager / ProcessInstance / CompensationPolicy）
- [x] 5.3 运行 `.\mvnw.cmd -pl device-job-app -am clean test-compile`
- [x] 5.4 运行 `.\mvnw.cmd -pl device-job-infrastructure -am test`
- [ ] 5.5 后端重启后，跑一次装盘成功 + 一次人为失败，验证状态、补偿、恢复与告警

## 6. Burn/Scan/Migrate 迁移

- [x] 6.1 定义 `TransferProcessState` / `TransferProcessAction`
- [x] 6.2 实现 `TransferProcessActions`：预备、装载、执行、归还
- [x] 6.3 实现 `TransferProcessDefinition`：完整状态转移与执行阶段分流
- [x] 6.4 实现 `TransferProcessManager` 与 BURN/SCAN/MIGRATE 执行策略
- [x] 6.5 实现 `TransferCompensationActions` 并注册到 `CompensationRegistry`
- [x] 6.6 `TaskDispatcher` 将 BURN/SCAN/MIGRATE 路由到 `TransferProcessManager`
- [x] 6.7 删除 `AbstractTransferSaga`/`BurnSaga`/`ScanSaga`/`MigrateSaga` 与 `SagaState`/`saga_state` 读写
- [x] 6.8 `EventDrivenSagaTest` 改为 `TransferProcessManagerTest`
- [x] 6.9 测试：BURN/SCAN/MIGRATE 成功、执行失败补偿、恢复
