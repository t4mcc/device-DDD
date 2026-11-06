## Why

文件目前只是不可变的清单元数据（`LogicalDiscFile`），系统无法表达“这份文件是否还在对象存储、是否已经刻录进光盘”。刻录、回迁、清理都只能靠任务台账反推，无法在文件维度直接判断数据是否安全、是否需要清理。

## What Changes

- 新增 `File` 业务聚合，持有 `fileId`、`logicalDiscId`、大小、路径、文件块清单，以及两个布尔状态：`online`（对象存储在线副本）和 `archived`（已归档到光盘）。
- 状态矩阵：`archived=false, online=true` 仅在线；`true,true` 在线+光盘双副本；`true,false` 仅光盘；`false,false` 为非法状态，正常情况下不允许出现。
- “进行中”状态由任务负责（`Task` / `ProcessInstance`），`File` 只在任务成功收敛后落到最终布尔值：
  - 刻录成功 → `archived = true`
  - 清理成功 → `online = false`
  - 回迁成功 → `online = true`
- 新增 `CLEAN` 任务类型，负责删除对象存储文件（`online → false`）；复用现有 `BURN`（`archived → true`）与 `MIGRATE`（`online → true`）成功事件驱动状态收敛。
- 新增文件归档状态策略，订阅任务完成事件，把成功任务对应文件的 `online`/`archived` 更新到最终状态；失败/取消不改文件状态。
- 保证不出现 `false,false`：任何会同时清空两份副本的操作序列 MUST 被拒绝或按规则规避。

## Capabilities

### New Capabilities

- `file-archive-state`: 文件聚合的在线/归档状态、状态矩阵约束、任务成功驱动的状态收敛，以及 `CLEAN` 清理任务。

### Modified Capabilities

<!-- openspec/specs/ 当前没有既有主规格需要修改。 -->

## Impact

- `device-job-domain`：新增 `File` 聚合、`FileId`、`FileArchiveState`/布尔字段、`FileRepository` 端口、文件状态变更事件。
- `device-job-case`：新增文件归档状态策略，订阅 `TaskCompletedEvent` 按任务类型收敛文件状态；新增 `CLEAN` 任务创建/执行。
- `device-job-infrastructure`：新增 `FileRepository`/Mapper/Converter、`FilePO` 持久化与迁移。
- `device-job-trigger`：新增 `CLEAN` 任务端点（若走任务接口）与文件状态只读查询。
- `device-job-app`：Flyway 迁移新增文件表与状态列。
- 测试：状态矩阵约束、刻录/清理/回迁成功收敛、失败不改状态、`false,false` 非法。
