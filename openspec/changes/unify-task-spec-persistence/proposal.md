## Why

`Task` 聚合已经用 `TaskSpec` 表达任务类型与类型专属参数，但持久化 `TaskPO` 仍把这些参数平铺成 `disc_id`、`drive_id`、`magazine_id`、`logical_disc_id`、`target_*`、`file_ids`、`migrate_return_mode`、`device_id` 等大量可空列。每新增一种任务类型都要改表，任务查询和 UI 也被迫围绕这些单一资源 ID 建模，无法表达“一张任务只有一份 spec 参数”的业务语义。

## What Changes

- **BREAKING**：`task` 表用单一 `spec` JSON 列保存任务参数，删除上述资源/设备列。
- `TaskPO` 只保留任务身份、编码、类型、`spec`、状态与错误信息。
- 新增 `TaskSpecCodec`：
  - `encode(TaskSpec)`：把 17 种任务规格编码为带 `type` 的扁平 JSON。
  - `decode(json, TaskType)`：按任务类型还原对应 `TaskSpec`。
  - `toView(json)`：转换为查询/UI 使用的 `TaskSpecVO`。
- `TaskConverter` 改为 `Task` 基础字段 + `TaskSpecCodec` 映射，不再逐类型写列。
- 任务查询 `TaskVO` 用 `spec` 替换 `deviceId`、`discId`、`driveId`、`magazineId`、`logicalDiscId`、`fileIds` 等资源字段；任务 UI 改为展示“任务参数”，不再单独展示光盘/光驱 ID。
- 新增迁移：
  - 增加 `task.spec`。
  - 按 `task_type` 把旧列回填为 JSON。
  - 后续迁移删除旧列，最终 `task` 表只保留 `spec`。
- 流程记录 `process` 不变：它仍保存执行期的 disc/drive 等事实，用于流程追踪。
- 不改变任务创建、调度、执行和取消语义。

## Capabilities

### New Capabilities

- `task-spec-persistence`: 任务表单 `spec` 列、规格 JSON 编解码、历史数据回填、查询与界面参数视图。

### Modified Capabilities

<!-- openspec/specs/ 当前没有已归档的任务持久化规格；本变更新增 spec 持久化能力，并替代任务查询中按资源列展示的设计。 -->

## Impact

- `device-job-type`：`TaskPO` 改为 `spec` 字段；新增 `TaskSpecVO`；`TaskVO` 改为返回 `spec`。
- `device-job-infrastructure`：新增 `TaskSpecCodec`；改造 `TaskConverter`、`TaskQueryService`。
- `device-job-app`：新增 Flyway 迁移（加 `spec`、回填、删除旧列）。
- `device-job-trigger`：任务查询接口结构随 `TaskVO.spec` 调整。
- `device-job-ui`：任务列表/详情改为展示任务参数，移除资源 ID 列。
- 测试：17 种规格 JSON 往返、历史数据回填、任务查询与 UI 类型检查。
- 关系：本变更取代 `wire-task-ui-to-task-table` 中按 `discId`/`driveId`/`deviceId` 展示任务的设计；查询列表/分页/汇总接口保留。
