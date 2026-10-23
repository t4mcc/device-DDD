## 1. 公共基础

- [x] 1.1 从 `TransferProcessActions` 抽取 `TransferLoadReturnSupport`，只保留锁/绑定/预留/装载/归还的机械步骤
- [x] 1.2 在 `ProcessManager` 增加 ownership 判断：只处理 `definitionKey` 匹配自己的实例，非本类型事件直接忽略
- [x] 1.3 为 `ProcessManager` 增加 `definitionKey()`（或等价方法），供 dispatcher/recovery 识别 PM
- [x] 1.4 抽取任务终态完成的公共逻辑（`onProcessCompleted`），避免四个 PM 重复实现

## 2. BURN 独立流程

- [x] 2.1 新增 `BurnProcessState` / `BurnProcessAction`
- [x] 2.2 新增 `BurnProcessActions`，装载/归还复用 `TransferLoadReturnSupport`，执行阶段调用 `startBurn`
- [x] 2.3 新增 `BurnProcessDefinition`（key=`BURN`，仅处理 `TaskType.BURN`）
- [x] 2.4 新增 `BurnProcessManager`，订阅 BURN 执行事件和公共机械事件

## 3. SCAN 独立流程

- [x] 3.1 新增 `ScanProcessState` / `ScanProcessAction`
- [x] 3.2 新增 `ScanProcessActions`，执行阶段调用 `startScan`
- [x] 3.3 新增 `ScanProcessDefinition`（key=`SCAN`，仅处理 `TaskType.SCAN`）
- [x] 3.4 新增 `ScanProcessManager`，订阅 SCAN 执行事件和公共机械事件

## 4. MIGRATE 独立流程

- [x] 4.1 新增 `MigrateProcessState` / `MigrateProcessAction`
- [x] 4.2 新增 `MigrateProcessActions`，执行阶段调用 `startMigrate`
- [x] 4.3 新增 `MigrateProcessDefinition`（key=`MIGRATE`，仅处理 `TaskType.MIGRATE`）
- [x] 4.4 新增 `MigrateProcessManager`，订阅 MIGRATE 执行事件和公共机械事件

## 5. MOVE 与路由

- [x] 5.1 将 `TaskProcessManager` 收敛/重命名为 `MoveProcessManager`，仅处理 MOVE
- [x] 5.2 `TaskDispatcher` 注入四个 PM，按 `TaskType` 直接路由
- [x] 5.3 删除 `ProcessDefinitionRegistry` 及其引用
- [x] 5.4 删除 `TaskProcessManager`、`TransferProcessDefinition`、`TransferProcessActions`、`TransferProcessState`、`TransferProcessAction`
- [x] 5.5 全局确认无 `switch (taskType)` 的 transfer 执行分支

## 6. 恢复与历史数据

- [x] 6.1 `ProcessRecovery` 注入 `List<ProcessManager>`，按 `definitionKey` 选择 PM
- [x] 6.2 未知/历史 `TRANSFER` 实例标记 `MANUAL_REQUIRED`，不自动选 PM
- [x] 6.3 新增 `V38__retire_transfer_definition.sql`，将运行中的 `TRANSFER` 实例置为 `MANUAL_REQUIRED`
- [x] 6.4 确认 `ProcessWatchdog`、查询接口无需改动且 `definitionKey` 正确返回

## 7. 测试

- [x] 7.1 新增 BURN/SCAN/MIGRATE 各自 PM 的路由测试（dispatcher 选择正确 PM）
- [x] 7.2 新增三个 PM 的成功流程测试，验证执行阶段分别调用 `startBurn`/`startScan`/`startMigrate`
- [x] 7.3 新增跨类型事件测试：其他 PM 的完成/失败事件不推进当前实例
- [x] 7.4 新增取消、超时、失败终态、恢复测试，覆盖四个 PM
- [x] 7.5 将现有 MOVE 测试改用 `MoveProcessManager`，删除 registry/TaskProcessManager 依赖

## 8. 文档与验证

- [x] 8.1 更新 `AGENTS.md`：四类 PM 列表、dispatcher 路由、移除 registry/TransferProcessDefinition
- [x] 8.2 更新 `docs/应用编排图.puml`、`docs/领域模型图.puml`：四个 PM 与独立定义
- [x] 8.3 运行 `.\mvnw.cmd -pl device-job-app -am clean test`，确认全绿
- [x] 8.4 启动 dev（8081）验证 BURN/SCAN/MIGRATE/MOVE 各自由对应 PM 推进，查询 `definitionKey` 正确
