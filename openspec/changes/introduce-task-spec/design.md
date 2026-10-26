## Context

`Task` 当前是“瘦聚合”，但资源字段仍然平铺：`magazineId`、`discId`、`driveId`、`targetLocation` 都是可空字段，通过注释说明只对某些任务类型有效。资源与任务类型的耦合是真实业务规则，但当前表达是隐式的：

- 非法组合可以构造：刻录任务带 `magazineId`、开匣任务带 `driveId`。
- 校验散落在 `Task.createXxx`、控制器和处理器中。
- 处理器必须先判断 `taskType`，再读取可能为空的字段，容易遗漏。

本次把“任务类型 + 资源”合并为多态 `TaskSpec`，让类型系统表达业务约束。HTTP、领域事件、数据库列和读模型协议保持不变。

## Goals / Non-Goals

**Goals:**

- 用密封 `TaskSpec` 表达每种任务需要的资源，非法组合不可构造。
- `Task` 只保留公共字段和 `TaskSpec spec`，任务类型由 `spec.type()` 提供。
- 工厂方法只负责选择 spec，不重复校验资源组合。
- 调度、资源分配、处理器和持久化转换都基于 spec 显式匹配。
- 保持现有任务状态机：`PENDING → RUNNING → SUCCESS/FAILED/CANCELLED`。

**Non-Goals:**

- 不改变 HTTP 请求/响应、领域事件字段、数据库表结构或前端协议。
- 不引入新的 Process Manager、Saga 或补偿机制。
- 不改变 `/api/devices/*` 手动接口。
- 不在本次处理测试改造；测试按用户要求延后。

## Decisions

### 决策 1：密封 `TaskSpec` + 每种任务一个实现

- `TaskSpec` 位于 `org.dxy.domain.model.aggregate.spec`，是 sealed interface，核心方法为 `TaskType type()`。
- 具体实现：
  - `BurnSpec(DiscId discId, DriveId driveId)`
  - `ScanSpec(DiscId discId, DriveId driveId)`
  - `MigrateSpec(DiscId discId, DriveId driveId)`
  - `MoveSpec(DiscId discId, DriveId driveId)`
  - `OpenMagazineSpec(MagazineId magazineId)`
  - `CloseMagazineSpec(MagazineId magazineId)`
  - `PickDiscSpec(DiscId discId)`
  - `PlaceDiscSpec(DiscId discId, DriveId driveId, DiscPosition targetLocation)`
  - `EjectTraySpec(DriveId driveId)`
  - `RetractTraySpec(DriveId driveId)`
- `Task` 只保留 `taskId`、`spec`、`deviceId`、`status`、`errorCode`、`errorReason`。
- **理由**：资源字段只存在于对应 spec，类型系统直接阻止非法组合；`TaskType` 仍由 `spec.type()` 表达，不增加第二套类型字段。
- **备选**：继续平铺字段 + 校验。放弃，隐式耦合无法靠编译器保护。

### 决策 2：资源分配通过 spec 替换完成

- `BurnSpec` / `ScanSpec` / `MigrateSpec` / `MoveSpec` 创建时都要求光盘和目标光驱非空；`assign(...)` 仍保留用于资源替换。
- `Task.assignDiscAndDrive` / `foundDiscAndDrive` 调用 `spec.assign(...)`，用新 spec 替换，不修改公共字段。
- 单步动作 spec 不支持资源分配；若调用则保持原 spec，不伪造字段。
- **理由**：资源分配是任务生命周期的一部分，但仍由 spec 自己决定哪些字段可变。
- **备选**：让 policy 直接改 Task 字段。放弃，会重新引入散落写字段。

### 决策 3：调度和处理器按 spec 匹配

- `TaskDispatcher` 使用 `task.spec().type()` 做日志和路由；对 `DiscDriveSpec` 读取 `discId/driveId`，对单步动作 spec 直接路由。
- `MoveTaskHandler` 只接受 `MoveSpec`，`DeviceActionTaskHandler` 按 `OpenMagazineSpec` 等具体 spec 分支。
- `TaskTerminationPolicy` 从 spec 读取 drive；没有 drive 的 spec 不释放光驱。
- **理由**：处理器只处理自己认识的 spec，避免再次读取可空字段。
- **兼容**：`Task.getTaskType()` 保留为 `spec.type()` 的委托，供现有事件和日志使用；平铺资源 getter 删除。

### 决策 4：持久化适配器负责 spec ↔ 平铺列

- `Task` 表结构不变，仍保存 `task_type`、`disc_id`、`drive_id`、`magazine_id`、`target_*`。
- `TaskConverter` 在 `toPO` 时按 spec 写出对应列；在 `toDomain` 时按 `task_type` 构造对应 spec。
- 旧数据按 `task_type` 恢复；未知/非法列组合在转换时直接报错，不静默构造非法 spec。
- **理由**：领域模型可以多态，数据库保持简单；避免一次性迁移所有读模型。

### 决策 5：事件和 API 保持稳定

- 现有 `*TaskCreatedEvent` 字段不变；工厂从 spec 读取值填入事件。
- `POST /api/tasks/*` 请求和 `TaskResult` 不变。
- 任务读模型继续使用 `task_type` 和现有列，不需要新增动作列。
- **理由**：本次是领域建模重构，不应影响外部契约。

## Risks / Trade-offs

- **[调用点需要从 getter 改为 spec 匹配]** → 先编译驱动，逐个替换；保留 `getTaskType()` 减少事件代码改动。
- **[资源创建时必须齐全]** → 四个需光盘/光驱的任务在 spec 构造期校验；资源替换仍通过 `assign`。
- **[旧数据非法组合]** → `TaskConverter.toDomain` 严格校验；无法识别时抛异常，避免静默错误。
- **[测试暂时不更新]** → 生产代码先编译通过；测试按用户要求延后修正。

## Migration Plan

1. 新增 `TaskSpec` 和十个 spec 实现。
2. 重构 `Task`：字段、工厂、`start/complete/fail`、资源分配、`getTaskType()`。
3. 更新 `TaskConverter` 的 spec ↔ PO 映射。
4. 更新 `TaskDispatcher`、`MoveTaskHandler`、`DeviceActionTaskHandler`、资源 policy。
5. 更新 `AGENTS.md` 领域模型说明。
6. 回滚：恢复 `Task` 平铺字段和旧工厂；数据库无变化。

## Open Questions

- `BurnSpec` 等四个 spec 是否抽一个 `DiscDriveTaskSpec` 子接口，还是保持独立 record？本次倾向独立 record + 公共访问方法，避免过度抽象。
- 是否需要在 `TaskSpec` 上提供统一的 `resources()` 只读视图供日志使用？本次不做，日志按具体 spec 读取。
