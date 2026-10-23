## Why

BURN、SCAN、MIGRATE 虽然已经有独立 PM 和定义，但三个 `*ProcessActions` 仍共用 `TransferLoadReturnSupport`。这意味着一类流程的装载/归还步骤被抽到共享 helper 后，修改任一流程都可能影响另外两类，和“每个流程单独实现”的目标不一致。需要把动作实现彻底拆开，让每个流程的动作类自包含。

## What Changes

- **BREAKING** 删除 `TransferLoadReturnSupport` 共享业务 helper。
- 将锁、绑定、预留、转筒、开关盘匣、取放盘、抽片、归还等全部步骤分别内联到：
  - `BurnProcessActions`（刻录流程）
  - `ScanProcessActions`（扫描流程）
  - `MigrateProcessActions`（回迁流程）
- 每个 actions 类保留自己的私有 `device` / `drive` / `magazine` / `save` 辅助方法，不再依赖其他流程的动作实现。
- 三个 process definition 只依赖各自的 actions；修改一个流程的动作不会影响另外两个。
- 保留 `ProcessManager` 生命周期基类（持久化、取消、超时、重试、恢复、终态收敛）和 `AbstractTaskProcessManager` 的通用事件分发；本次只移除**业务动作**共享。
- 不改变设备动作顺序、领域事件、HTTP API、前端协议或数据库结构。

## Capabilities

### New Capabilities

- `self-contained-transfer-actions`: 每个 transfer 流程拥有完整、独立、不共享业务动作实现的 actions 类。

### Modified Capabilities

<!-- openspec/specs/ 为空，无既有主规格需要修改。 -->

## Impact

- `device-job-case`：删除 `TransferLoadReturnSupport`；扩充 `BurnProcessActions`、`ScanProcessActions`、`MigrateProcessActions`，各自包含完整机械步骤。
- 测试：调整 `TransferExecutionActionsTest` 及流程测试的构造方式，不再 mock 共享 helper；验证三个流程各自独立执行。
- 文档：`AGENTS.md`、`docs/应用编排图.puml`、`docs/领域模型图.puml` 删除共享 helper 描述，标注 actions 自包含。
- 无 API、事件、数据库或前端变更。
