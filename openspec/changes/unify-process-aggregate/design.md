## Context

当前领域层的流程模型是五个独立聚合：`Burn`、`Scan`、`Move`、`Fetch`、`Flip`。它们的状态字段、`create/load`、`complete/fail/cancel/markUnknown/requireManual` 以及 `getProcessType()` 几乎完全重复，真正的差异只有各自持有的业务字段。持久化侧已经统一到 `process_record` 单表，但仓储仍有五个 `save` 重载，转换器也有五个 `toPO` 重载。

参考项目 `com.vale.hub` 的 `Process` 聚合采用另一种表达：聚合只承载流程身份、所属任务、生命周期状态和尝试次数，业务差异由 sealed `ProcessSpec` 描述。这样既保留类型安全，也让“新增一种流程”从“新增聚合 + ID + 仓储重载 + 转换器重载”收敛为“新增一个规格”。

本项目的约束是不能改变现有流程状态语义、不能改 `process_record` 表结构、不能影响任务调度与设备回执链路。

## Goals / Non-Goals

**Goals:**

- 用一个 `Process` 聚合统一五类流程的身份、任务关联、状态和尝试次数。
- 用 sealed `ProcessSpec` 及五个规格表达刻录、扫描、移盘、回迁、翻盘的业务差异。
- 用一个 `ProcessId`、一个 `save(Process)`、一个 `Process <-> ProcessPO` 映射替代五套重复代码。
- 保持现有 manager/executor/handler 分层、流程阶段划分和外部接口不变。
- 让新增流程类型只需要新增规格与对应编排，不再新增聚合和仓储重载。

**Non-Goals:**

- 不引入参考项目的 `PENDING`/`SUCCESS` 状态，不改变现有 `ProcessStatus`。
- 不在本次引入自动重试、`MAX_ATTEMPTS` 上限或补偿策略；`attemptCount` 只保留并透传。
- 不修改 `Task`、`TaskSpec`、`TaskScheduler` 的职责与语义。
- 不修改 `process_record` 表结构，不做历史数据迁移。
- 不重写流程阶段类、设备执行器和设备回执路由。

## Decisions

### 1. 通用 `Process` 聚合 + sealed `ProcessSpec`

`Process` 持有：

- `ProcessId processId`
- `TaskId taskId`
- `ProcessSpec spec`
- `ProcessStatus status`
- `int attemptCount`

业务字段全部下沉到规格：

- `BurnProcessSpec(discId, driveId, logicalDiscId)`
- `ScanProcessSpec(discId, driveId)`
- `MoveProcessSpec(discId, deviceId, sourceLocation, targetLocation)`
- `FetchProcessSpec(discId, driveId, logicalDiscId)`
- `FlipProcessSpec(discId, side)`

`Process.getProcessType()` 委托 `spec.type()`，避免聚合与规格出现类型不一致。

**备选方案：**

- 保留五个聚合，抽公共基类。放弃：仍然需要五个 ID、五个仓储重载和五个转换器重载，扩展成本没有真正下降。
- 用一个 `Map<String,Object>` 存业务字段。放弃：丢失类型安全，规格无法自解释。

### 2. 一个 `ProcessId`，删除五个流程 ID

新增 `ProcessId` 值对象，替代 `BurnId`/`ScanId`/`MoveId`/`FetchId`/`FlipId`。`process_record.id` 仍是主键，流程类型由 `process_type` 区分。

**理由：** 同一张流程表、同一套生命周期，不应该有五种主键类型；资源 ID（光盘、光驱、设备、逻辑盘）仍保留各自的类型。

### 3. 保留现有状态枚举，迁移规则集中在聚合

保留 `RUNNING`/`COMPLETED`/`FAILED`/`CANCELLED`/`UNKNOWN`/`MANUAL_REQUIRED`，因为它们承载了设备结果未知、人工接管等当前业务语义，改成参考项目的 `PENDING`/`SUCCESS` 会破坏查询和人工处理链路。

状态迁移规则：

- 创建后为 `RUNNING`。
- `complete()`：`RUNNING -> COMPLETED`；重复 `COMPLETED` 幂等；其他终态抛出领域异常。
- `fail()`：`RUNNING/UNKNOWN -> FAILED`；重复 `FAILED` 幂等；其他终态抛出领域异常。
- `cancel()`：`RUNNING -> CANCELLED`；重复 `CANCELLED` 幂等；其他终态抛出领域异常。
- `markUnknown()`：`RUNNING -> UNKNOWN`；重复 `UNKNOWN` 幂等。
- `requireManual()`：`RUNNING/UNKNOWN -> MANUAL_REQUIRED`；重复 `MANUAL_REQUIRED` 幂等。
- `isTerminal()` 只把 `COMPLETED/FAILED/CANCELLED` 视为最终态；`UNKNOWN` 与 `MANUAL_REQUIRED` 是“待人工确认”状态。

**理由：** 保留既有语义，同时把状态迁移从五个类里收拢到一处。

### 4. 规格镜像现有字段与可空性，不新增约束

规格字段与当前五个聚合一一对应。`MoveProcessSpec` 的 `sourceLocation`/`targetLocation` 仍允许为空，因为现有 `MoveProcessManager` 在创建流程时尚未解析位置；本次不引入新的非空校验，避免改变运行期行为。

**备选方案：** 在规格构造器里强制所有资源非空。放弃：会让现有移盘启动路径失败，属于行为变更，超出本次范围。

### 5. 单表映射收敛为一个转换器

`ProcessConverter` 只保留：

- `ProcessPO toPO(Process process)`
- `Process toDomain(ProcessPO po)`

`toPO` 根据 `spec` 写业务列；`toDomain` 根据 `process_type` 构造对应规格，再 `Process.load(...)`。`ProcessRepository` 只保留 `save(Process)`、`hasRunning(taskId)`、`existsByTaskId(taskId, processType)`。

**理由：** `ProcessPO` 已包含所有业务列，单表模型不需要五套转换器；新增流程类型时只需扩展 spec 与 switch 分支。

### 6. 应用层只依赖通用聚合

- 各 manager 创建 `Process.create(ProcessId, taskId, spec)`。
- finalizer 接收 `Process`，调用聚合状态方法后保存。
- 阶段类、设备执行器、回执路由保持不变。
- `MoveProcessManager` 使用 `MoveProcessSpec`，不再依赖 `Move` 聚合。

**理由：** 保持编排层职责不变，把变化限制在领域模型与持久化映射。

### 7. 与 `align-process-with-vale-hub` 的关系

该变更此前引入“每类流程一个聚合”。本次在领域模型层面用“一个通用聚合 + 多个规格”替代这一建模方式，但保留其 manager/executor/handler 分层与单流程表方向。`align-process-with-vale-hub` 尚未归档，实施时应以本变更为准。

## Risks / Trade-offs

- **[类型安全下降]** 通用聚合不再在编译期区分五类流程 → 使用 sealed `ProcessSpec` 与穷举 switch，让规格类型在编译期可检查。
- **[转换器分支遗漏]** 新增流程类型时可能忘记扩展映射 → 使用 `ProcessType` 的穷举 switch，缺少分支时编译失败。
- **[可空字段]** `MoveProcessSpec` 保留可空位置字段 → 明确记录为“启动期允许为空、执行阶段解析”，避免在规格层误加约束。
- **[状态语义偏离参考项目]** 保留 `UNKNOWN`/`MANUAL_REQUIRED` 与参考项目不同 → 在规格与设计中明确这是本项目设备不确定性与人工接管的必要语义。
- **[与未归档变更冲突]** 两个变更都涉及流程聚合 → 在 proposal/design 中声明本变更替代旧建模，实施时删除旧的五聚合代码，避免两套模型并存。

## Migration Plan

1. 在领域层新增 `Process`、`ProcessId`、`ProcessSpec` 与五个规格。
2. 收敛 `ProcessRepository` 为 `save(Process)`，改造 `ProcessConverter` 为单聚合映射。
3. 改造 Burn/Scan/Move/Fetch manager、finalizer 与相关阶段类，改用通用聚合和规格。
4. 删除 `Burn`/`Scan`/`Move`/`Fetch`/`Flip` 聚合与五个 ID 值对象。
5. 编译整个 reactor，补充流程状态、规格派生和 PO 往返测试。
6. 数据库无迁移；回滚时恢复旧聚合与仓储重载即可，`process_record` 数据不受影响。

## Open Questions

- 后续是否引入 `MAX_ATTEMPTS` 与自动重试？本次只保留 `attemptCount` 字段，不改变重试行为。
- `UNKNOWN` 与 `MANUAL_REQUIRED` 是否需要在未来合并为一个“待人工确认”状态？本次保留现状。
- `ProcessSpec` 是否需要在未来承载盘面、机械手等更多执行参数？当前按现有五个聚合字段建模。
