## 1. BURN 动作自包含

- [x] 1.1 在 `BurnProcessActions` 注入 `DeviceRepository` / `MagazineRepository` / `DriveRepository` / `DiscRepository` / `StateSyncPolicy` / `EventBus`
- [x] 1.2 将锁、绑定、预留、转筒、开匣、取盘、关匣、移动、弹片、放盘、收片内联到 `BurnProcessActions`
- [x] 1.3 将归还阶段弹片、取盘、收片、转筒、开匣、移动、放盘、关匣内联到 `BurnProcessActions`
- [x] 1.4 增加 `device` / `drive` / `magazine` / `requirePosition` / `save` 私有方法
- [x] 1.5 删除 `BurnProcessActions` 对 `TransferLoadReturnSupport` 的依赖

## 2. SCAN 动作自包含

- [x] 2.1 在 `ScanProcessActions` 注入仓储、`StateSyncPolicy`、`EventBus`
- [x] 2.2 将完整装载/归还步骤内联到 `ScanProcessActions`
- [x] 2.3 增加与 BURN 相同的私有辅助方法（各自独立，不引用 BURN）
- [x] 2.4 删除 `ScanProcessActions` 对 `TransferLoadReturnSupport` 的依赖

## 3. MIGRATE 动作自包含

- [x] 3.1 在 `MigrateProcessActions` 注入仓储、`StateSyncPolicy`、`EventBus`
- [x] 3.2 将完整装载/归还步骤内联到 `MigrateProcessActions`
- [x] 3.3 增加与 BURN 相同的私有辅助方法（各自独立，不引用 BURN）
- [x] 3.4 删除 `MigrateProcessActions` 对 `TransferLoadReturnSupport` 的依赖

## 4. 删除共享 helper

- [x] 4.1 删除 `TransferLoadReturnSupport` 类及 `transfer/support` 空目录
- [x] 4.2 全局搜索确认无 `TransferLoadReturnSupport` 引用
- [x] 4.3 确认三个 `*ProcessDefinition` 只依赖各自的 `*ProcessActions`

## 5. 测试改造

- [x] 5.1 修改 `TransferExecutionActionsTest`，不再 mock `TransferLoadReturnSupport`，直接构造三个 actions
- [x] 5.2 更新 BURN 全流程测试的 actions 构造，直接注入仓储/`DeviceExecution`/`StateSyncPolicy`/`EventBus`
- [x] 5.3 为 SCAN/MIGRATE 增加动作独立性测试，验证执行阶段分别调用 `startScan`/`startMigrate`
- [x] 5.4 增加回归断言：装载/归还动作顺序和事件类型不变
- [x] 5.5 运行 `.\mvnw.cmd -pl device-job-case -am test`，确认三个流程测试通过

## 6. 文档与验证

- [x] 6.1 更新 `AGENTS.md`：删除共享 helper 描述，说明三个 actions 自包含
- [x] 6.2 更新 `docs/应用编排图.puml`、`docs/领域模型图.puml`：删除 `TransferLoadReturnSupport` 节点/说明
- [x] 6.3 运行 `.\mvnw.cmd -pl device-job-app -am clean test`，确认全绿
- [x] 6.4 启动 dev（8081）验证 BURN/SCAN/MIGRATE 仍分别由自己的 actions 推进，事件与 API 不变
