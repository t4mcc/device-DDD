## Why

任务页面仍绑定在已退役的 `task_group` / 读模型接口上，调用 `/api/device/task-groups` 等已不存在的地址；状态词表也停留在 `INIT/READY/COMPLETED`，与当前 `TaskStatus` 不一致。后端已经有 `task` 表和 `process` 表，但没有面向界面的任务查询接口，导致任务页无法展示真实任务数据与流程记录。

## What Changes

- 新增任务只读查询能力：
  - 任务列表：按 `status`、`taskType` 过滤，按创建时间倒序分页。
  - 任务汇总：按状态统计总数、待调度、执行中、成功、失败、已取消。
  - 任务详情：返回任务字段与所属流程记录。
- 新增后端查询对象与接口：
  - `TaskVO`、`TaskPageVO`、`TaskSummaryVO`、`TaskDetailVO`。
  - `TaskQueryService` 直接读取 `task` 表，并复用现有流程查询读取 `process`。
  - `/api/tasks` 列表、`/api/tasks/summary` 汇总、`/api/tasks/{taskId}` 详情。
- 新增任务查询索引迁移，支持按状态/类型与创建时间分页。
- **BREAKING（前端内部）**：移除任务组/读模型 API 与 `TaskGroup` 类型，任务页改为调用真实任务接口。
- UI 优化：
  - 任务列表展示任务编码、类型、状态、设备、光盘/光驱、创建时间。
  - 顶部统计改为后端汇总，不再从当前页数据估算。
  - 状态与类型词表对齐当前 `TaskStatus`、`TaskType`。
  - 展开行展示该任务的流程记录，而不是虚构的“子任务”。
  - 详情弹窗展示任务字段、错误信息与流程列表。
  - 增加分页、加载态、空态与筛选重置。
- 不改变任务创建、取消、调度与流程执行语义。

## Capabilities

### New Capabilities

- `task-query-api`: 从 `task` 表读取任务列表、汇总与详情，并组合 `process` 流程记录。
- `task-management-ui`: 任务管理页的状态/类型词表、筛选、分页、统计、流程展开与详情展示。

### Modified Capabilities

<!-- openspec/specs/ 当前没有已归档的任务查询规格；本变更新增读取能力。 -->

## Impact

- `device-job-type`：新增 `TaskVO`、`TaskPageVO`、`TaskSummaryVO`、`TaskDetailVO`。
- `device-job-infrastructure`：新增 `TaskQueryService`，读取 `TaskPO` 并复用 `ProcessQueryService`。
- `device-job-trigger`：新增任务查询 Controller（`/api/tasks` 下 GET 接口）。
- `device-job-app`：新增 Flyway 迁移，为任务列表筛选与分页补充索引。
- `device-job-ui`：更新任务 API、类型定义、任务列表页与详情弹窗；移除任务组接口引用。
- 测试：任务查询过滤/分页/汇总、详情组合、Controller 契约与前端类型检查。
