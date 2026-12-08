## Why

流程聚合已经用 `ProcessSpec` 表达 Burn/Scan/Move/Fetch/Flip 的执行参数，但 `ProcessPO` 仍把这些参数平铺成 `disc_id`、`drive_id`、`logical_disc_id`、`device_id`、`source_location`、`target_location`、`side` 等列。每新增一种流程都要改表，流程查询和任务详情也只能围绕单个光驱/光盘 ID 展示，无法表达“一条流程只有一份 spec 参数”的模型。

## What Changes

- **BREAKING**：`process` 用单一 `spec` JSON 保存流程参数，删除上述资源/位置列。
- `ProcessPO` 只保留流程身份、所属任务、流程类型、状态、尝试次数与审计字段。
- 新增 `ProcessSpecCodec`：
  - 对 `BurnProcessSpec`、`ScanProcessSpec`、`MoveProcessSpec`、`FetchProcessSpec`、`FlipProcessSpec` 做扁平 JSON 编解码。
  - 提供 `toView` 供查询/UI 使用 `type + params`。
- `ProcessConverter` 改为基础字段 + `spec` 编解码，不再逐类型写列。
- `ProcessVO` 删除资源字段，新增 `ProcessSpecVO spec`。
- 任务详情与任务列表展开的流程记录改为展示流程参数摘要/详情，而不是光盘/光驱/设备列。
- 新增迁移：
  - 增加 `process.spec`。
  - 按 `process_type` 回填旧列。
  - 后续迁移删除旧资源/位置列。
- 不改变 `Process` 聚合、管理器、执行器和流程状态语义。

## Capabilities

### New Capabilities

- `process-spec-persistence`: 流程表 `spec` 列、流程规格 JSON 编解码、历史数据回填、流程查询与界面参数视图。

### Modified Capabilities

<!-- openspec/specs/ 当前没有已归档的流程持久化规格；本变更新增流程 spec 持久化能力，并替代任务查询中按流程资源列展示的设计。 -->

## Impact

- `device-job-type`：`ProcessPO` 改为 `spec` 字段；新增 `ProcessSpecVO`；`ProcessVO` 改为返回 `spec`。
- `device-job-infrastructure`：新增 `ProcessSpecCodec`；改造 `ProcessConverter`、`ProcessQueryService`。
- `device-job-app`：新增 Flyway 迁移（加 `spec`、回填、删除旧列）。
- `device-job-ui`：任务详情/展开的流程表改为展示流程参数，移除流程级资源 ID 列。
- 测试：5 种流程规格 JSON 往返、`ProcessConverter`、流程查询与 UI 类型检查。
- 关系：本变更与 `unify-task-spec-persistence` 一致，把任务和流程的事实参数都收敛为单份 spec。
