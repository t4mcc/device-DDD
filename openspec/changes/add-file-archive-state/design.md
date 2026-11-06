## Context

当前文件只是 `LogicalDiscFile` 这种不可变清单，只有 `fileId`、大小、路径和文件块，没有“是否还在对象存储、是否已刻录进光盘”的生命周期状态。刻录、回迁、清理都需要文件维度判断数据副本是否安全，例如清理前必须确认文件已归档，回迁后要能标记对象存储副本恢复。

系统已有统一任务模型：`BURN`、`MIGRATE` 是任务类型，任务进行中状态由 `Task` / `ProcessInstance` 管理。本设计把“文件最终落在哪个副本”从任务中拆出来，交给 `File` 聚合；任务只负责过程，成功后通过事件把 `File` 收敛到最终布尔状态。

## Goals / Non-Goals

**Goals:**

- 用 `File` 聚合表达 `online`（对象存储在线副本）与 `archived`（已归档到光盘）。
- 仅两个布尔值表达状态，进行中状态不进入 `File`。
- 任务成功才改状态：BURN → `archived=true`；CLEAN → `online=false`；MIGRATE → `online=true`。
- 禁止 `false,false`，任何会同时清空两份副本的操作被拒绝。

**Non-Goals:**

- 不实现真实的对象存储读写/删除硬件；只定义端口，实际 I/O 由后续适配器负责。
- 不把任务重试、失败重试、取消等过程语义放进 `File`。
- 不改变现有 BURN/MIGRATE 的硬件执行链路，只在其成功后追加状态收敛。
- 不做前端管理页面；只提供文件状态只读查询。

## Decisions

### 1. 引入 `File` 聚合，复用现有 `logical_disc_file` 表

`File` 是聚合根，字段为 `fileId`（`Long`）、`logicalDiscId`、`fileSize`、`filePath`、`online`、`archived`。文件块清单不常驻聚合，按需从文件块表读取，避免单盘海量文件占用内存。

- 复用现有 `logical_disc_file` 表，新增 `online`、`archived` 两个 `TINYINT` 列，避免再造一张文件表。
- `File` 提供 `markArchived()`、`markOnlineRemoved()`、`markOnlineRestored()`，各自幂等；初始入盘状态为 `online=true, archived=false`。
- 聚合构造函数保证不会创建 `false,false`。
- **理由**：文件状态属于文件自身，必须能约束不变量；复用现有表减少迁移和数据一致性负担。
- **备选**：新建 `file` 表并与 `logical_disc_file` 关联。放弃，因为同一实体会被写两次。

### 2. 任务负责过程，`File` 只记录最终结果

`File` 不保存 `TaskId` 或进行中状态。任务成功事件由 `FileArchiveStatePolicy` 订阅，按任务类型和目标文件收敛状态：

- `TaskCompletedEvent` 且 `taskType == BURN`：取 `BurnSpec.logicalDiscId`，把该逻辑盘所有文件 `markArchived()`。
- `TaskCompletedEvent` 且 `taskType == MIGRATE`：取 `MigrateSpec` 的目标，把文件 `markOnlineRestored()`。
- `TaskCompletedEvent` 且 `taskType == CLEAN`：取 `CleanSpec.fileIds`，对每个文件 `markOnlineRemoved()`。
- 失败/取消事件不更新；重复完成事件按幂等方法处理，不重复变更。

**理由**：任务生命周期已经由 `Task`/`ProcessInstance` 完整管理，文件只需在成功后落最终状态，避免两套状态机。

### 3. 新增 `CLEAN` 任务类型，走统一任务入口

新增 `TaskType.CLEAN`、`CleanSpec(List<FileId>)`、`FileId` 值对象，以及对应的 `TaskFactory`、`TaskCreationStrategy`、`TaskExecutor`、typed request DTO 和 `TaskController` 端点。

- `CleanTaskExecutor` 调用 `ObjectStorage` 端口删除目标文件；成功才 `task.complete`，失败 `task.fail`。
- `CLEAN` 针对具体文件，`CleanSpec` 持有 `fileIds`；清理前由策略或执行器校验目标文件 `archived=true`，否则拒绝，避免 `false,false`。
- **理由**：清理是独立业务操作，复用任务台账与统一调度；不新增同步设备控制端点。

### 4. 扩展 MIGRATE 携带 `logicalDiscId`

`MigrateSpec` 增加可空 `logicalDiscId`（与 `BurnSpec` 一致），`MigrateTaskCreatedEvent`、`CreateTaskCommand`、`TaskFactory`、`TaskConverter` 同步透传。回迁成功后 `FileArchiveStatePolicy` 依据 `logicalDiscId` 把该逻辑盘文件 `online=true`。

- 旧的不带 `logicalDiscId` 的 MIGRATE 保持兼容，只是不回写文件状态。
- **理由**：回迁的对象是“一个逻辑盘的文件”，按逻辑盘批量标记最直接。

### 5. 状态收敛策略幂等且事务内执行

`FileArchiveStatePolicy` 订阅 `TaskCompletedEvent`，在事务内读取目标文件并更新。每个 `File` 状态方法只在目标值未达时才变更，重复事件直接返回。多个任务对同一文件的竞争由设备串行调度和数据库行锁兜底。

### 6. 持久化与查询

- Flyway 新增迁移：`logical_disc_file` 增加 `online`、`archived`（默认 `online=1, archived=0`），并回填历史数据。
- 新增 `FileRepository`：按 ID、按逻辑盘、按文件 ID 集合查询和保存。
- 新增 `FileStatusQueryController` 只读查询，返回 `fileId`、`logicalDiscId`、`online`、`archived`。

## Risks / Trade-offs

- **[对象存储真实 I/O 未实现]** → 只定义 `ObjectStorage` 端口，CLEAN 执行器先以桩实现，接真实存储时替换。
- **[状态与真实副本可能短暂不一致]** → 任务成功是写对象存储/刻录完成后的信号，`File` 状态以任务成功为准；I/O 失败会先让任务失败，不写状态。
- **[清理已归档文件的约束]** → `CLEAN` 执行前校验 `archived=true`，否则失败；避免数据丢失。
- **[多任务并发更新同一文件]** → 依赖现有按设备串行调度；跨设备场景后续再补分布式锁。

## Migration Plan

1. 新增 Flyway 迁移，给 `logical_disc_file` 加 `online`/`archived` 并回填历史数据为 `online=1, archived=0`。
2. 新增 `File` 聚合、`FileRepository`、`FileArchiveStatePolicy`。
3. 扩展 `MIGRATE` 携带 `logicalDiscId`；新增 `CLEAN` 任务类型及其创建/执行/端点。
4. 在 BURN/MIGRATE/CLEAN 任务成功事件上收敛文件状态，先灰度验证刻录归档。
5. 回滚：关闭 `FileArchiveStatePolicy` 与 `CLEAN` 端点，删除新增列用单独回滚迁移。

## Open Questions

- `CLEAN` 的对外名称与目标粒度（单文件 vs 逻辑盘）需要与业务确认；本设计先按“目标文件集合”实现。
- `MIGRATE` 是否必须按逻辑盘批量回写，还是按单个文件，取决于回迁任务实际下发方式。
- 对象存储端口的删除/写入接口签名需在接真实存储时确定。
