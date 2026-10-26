## Why

当前 `Task` 把不同任务类型的资源平铺成可空字段：`magazineId`、`discId`、`driveId`、`targetLocation`，再用注释说明“仅某类型使用”。资源和 `TaskType` 的耦合是业务事实，但当前是隐式耦合：编译器无法阻止“刻录任务带盘匣 ID”“开匣任务带光驱 ID”等非法组合，校验散落在工厂、控制器和处理器中。

用密封的 `TaskSpec` 多态显式表达每种任务需要哪些资源，让非法组合不可构造，并把校验收敛到各 spec 的构造入口。

## What Changes

- 新增密封接口 `TaskSpec`，每个实现通过 `type()` 返回对应 `TaskType`：
  - `BurnSpec` / `ScanSpec` / `MigrateSpec`：光盘 + 目标光驱（创建时必须同时指定）
  - `MoveSpec`：光盘 + 目标光驱
  - `OpenMagazineSpec` / `CloseMagazineSpec`：盘匣
  - `PickDiscSpec`：光盘
  - `PlaceDiscSpec`：光盘 + 光驱或目标槽位
  - `EjectTraySpec` / `RetractTraySpec`：光驱
- `Task` 只保留 `taskId`、`TaskSpec spec`、`deviceId`、`status`、`errorCode`、`errorReason`；删除平铺的资源字段和 `taskType` 字段，任务类型由 `spec.type()` 提供。
- 新增 `TaskFactory` 作为唯一创建入口；`Task.createXxx` 保留为兼容委托，不重复实现创建逻辑。
- 删除 `Task.createBurn/createScan/...` 中重复的可空参数校验；各 spec 的构造/工厂负责“资源与任务类型”的合法性。
- `assignDiscAndDrive` / `foundDiscAndDrive` 仅对需要资源分配的任务类型生成新的 spec，其他类型保持原 spec。
- `TaskDispatcher`、`MoveTaskHandler`、`DeviceActionTaskHandler` 改为读取 `task.spec()`，按 spec 类型或 `spec.type()` 匹配，不再依赖散落字段。
- **BREAKING** 内部领域 API：`Task` 不再公开平铺 getter；应用层通过 `task.spec()` / `task.getTaskType()` 读取。HTTP、领域事件、数据库列和读模型协议保持不变。
- `TaskConverter` 负责 `TaskSpec` 与现有 `task` 表平铺列的双向映射；本次不新增数据库字段。

## Capabilities

### New Capabilities

- `task-spec-polymorphism`: 任务类型与资源组合的显式建模、任务工厂、资源分配和按 spec 路由的契约。

### Modified Capabilities

<!-- openspec/specs/ 当前为空，无既有主规格需要修改。 -->

## Impact

- `device-job-domain`：新增 `TaskSpec` 及十个 spec 实现，重构 `Task` 聚合、工厂、资源分配和事件字段读取。
- `device-job-case`：`TaskDispatcher`、`MoveTaskHandler`、`DeviceActionTaskHandler`、资源分配 policy 改为通过 spec 读取/替换资源。
- `device-job-infrastructure`：`TaskConverter` 增加 spec ↔ 平铺 PO 字段映射；不改变数据库结构。
- `device-job-trigger`：请求 DTO 不变；控制器仍按任务类型构造命令。
- `device-job-ui`：无协议变化。
- 测试：按用户要求暂不修改测试，待设计完成后再补齐 spec、转换器和路由测试。
