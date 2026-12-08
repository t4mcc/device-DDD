## Context

后端写侧的任务聚合已经落到 `task` 表，流程记录落在 `process` 表；`TaskController` 只提供创建与取消，`ProcessController` 只提供按任务查询流程。任务管理页仍调用已退役的 `/api/device/task-groups` 与 `TaskGroup.ResTaskReadNode`，状态词表也仍是旧的 `INIT/READY/COMPLETED`，因此页面无法展示真实任务。

本变更只增加只读查询与前端绑定，不触碰任务创建、调度和流程执行。

## Goals / Non-Goals

**Goals:**

- 提供读取 `task` 表的列表、汇总与详情接口。
- 任务列表支持状态/类型筛选、分页、创建时间倒序。
- 详情返回任务字段与所属 `process` 记录。
- 前端任务页改为真实接口，统一状态/类型词表。
- 移除任务组/读模型前端调用与类型。
- 为列表筛选与分页补充数据库索引。

**Non-Goals:**

- 不修改任务创建、取消、调度和流程推进。
- 不新增任务写接口，不改变 `TaskPO` / `task` 表结构。
- 不做服务端全文搜索、复杂排序或导出。
- 不在本变更中实现任务自动刷新/推送；仍由用户查询或页面进入时加载。
- 不修改任务组/读模型历史数据（相关代码直接移除）。

## Decisions

### 1. 查询侧放在基础设施层

新增 `TaskQueryService`（`device-job-infrastructure`），直接读取 `TaskPO`，与现有 `ProcessQueryService` 一致；不经过领域聚合，也不把查询逻辑塞进 `Task`。

**备选方案：** 通过 `TaskRepository` 加载聚合再映射。放弃：列表/分页/汇总只需要读模型字段，加载聚合会带来不必要的领域重建成本。

### 2. 新增任务查询 VO

- `TaskVO`：`taskId`、`taskCode`、`taskType`、`status`、`deviceId`、`discId`、`driveId`、`magazineId`、`logicalDiscId`、`fileIds`、`errorCode`、`errorReason`、`createTime`、`updateTime`。
- `TaskPageVO`：`items`、`total`、`page`、`size`。
- `TaskSummaryVO`：`total`、`pending`、`running`、`success`、`failed`、`cancelled`。
- `TaskDetailVO`：`task`（`TaskVO`）+ `processes`（`ProcessVO` 列表）。

`TaskVO` 不拼接设备名、光盘编码等跨表名称，避免查询服务承担展示聚合；界面先展示 ID，后续需要再扩展。

### 3. 接口设计

在 `/api/tasks` 下新增只读 Controller：

- `GET /api/tasks?status=&taskType=&page=1&size=20`
- `GET /api/tasks/summary`
- `GET /api/tasks/{taskId}`

校验：

- `status` 必须是 `TaskStatus` 枚举值；`taskType` 必须是 `TaskType` 枚举值。
- `page >= 1`，`1 <= size <= 100`；默认 `page=1`、`size=20`。
- 排序固定为 `create_time DESC, id DESC`。
- 查询不到详情时返回 `R.fail("任务不存在")`。

**备选方案：** 复用 `/api/device/tasks` 前缀。放弃：后端真实路径是 `/api/tasks`，前端已有 `/devicejob` 代理，统一走 `taskControl.ts` 更清晰。

### 4. 汇总按状态计数

`TaskQueryService.summary()` 对 `TaskStatus` 的 5 个状态分别执行 count，再返回总数与各状态数量。任务表规模可控，避免引入额外聚合表。

**备选方案：** 新增汇总表或定时快照。放弃：当前规模不值得引入第二份一致性负担。

### 5. 详情复用流程查询

`TaskDetailVO.processes` 由 `ProcessQueryService.findByTaskId(taskId)` 提供，不新增流程查询逻辑。前端详情与展开行都使用同一份流程数据。

### 6. 前端统一使用 `taskControl.ts`

新增任务查询 API 到 `src/api/modules/taskControl.ts`，使用 `deviceJob` 实例（`/devicejob` 代理），路径 `/api/tasks`。删除 `system.ts` 中的任务组函数、`index.ts` 中的 `TaskGroup`/旧 `Task.ResTask` 类型。

### 7. 前端页面结构

- 顶部统计改读 `/api/tasks/summary`，展示总数、待调度、执行中、成功、失败、已取消。
- 列表列：任务编码、类型、状态、设备、光盘/光驱、创建时间、操作。
- 筛选：状态、类型；查询按钮保留，新增重置。
- 分页：默认 20 条/页，使用 `el-pagination`。
- 展开行：懒加载该任务的流程记录（`TaskDetailVO` 或单独的流程查询），展示流程类型、状态、光盘、光驱、设备。
- 详情弹窗：调用 `/api/tasks/{taskId}`，展示任务编码、类型、状态、资源、错误信息、时间与流程表。
- 状态/类型标签覆盖当前枚举全部值；未知值回退显示原值。

### 8. 查询索引

新增迁移，为任务列表补充：

- `(status, create_time)`
- `(task_type, create_time)`
- `(create_time, id)`

不改变表结构，仅增加读取性能。

## Risks / Trade-offs

- **[任务表增长]** 无分页会拖慢页面 → 接口强制分页，默认 20 条，并补索引。
- **[旧状态残留]** 历史任务可能存在 `INIT/READY/COMPLETED` → 查询原样返回，前端标签对未知值回退显示；筛选仅支持当前枚举。
- **[前端接口切换不完整]** 仍残留任务组调用 → 删除 `getTaskGroup*`、`TaskGroup` 类型与页面引用，并通过类型检查确认无引用。
- **[详情两次读取不一致]** 任务与流程分两次查询 → 详情由同一请求组合返回；展开行允许轻微时间差。
- **[索引迁移成本]** 大表加索引会短暂锁表 → 当前任务表规模可控；迁移仅加索引，可回滚删除。

## Migration Plan

1. 新增 `TaskVO`/分页/汇总/详情 VO。
2. 新增 `TaskQueryService` 与 `/api/tasks` 查询 Controller。
3. 新增任务查询索引迁移。
4. 前端新增任务查询 API 与类型，改造任务列表/详情。
5. 删除任务组 API、类型与页面引用。
6. 编译后端、运行查询测试、前端类型检查与页面冒烟。
7. 回滚：移除查询 Controller/Service/迁移索引，前端恢复旧调用即可；任务数据不受影响。

## Open Questions

- 是否需要服务端返回设备名、光盘编码等展示名称？当前先返回 ID，避免跨表查询扩大范围。
- 是否需要自动刷新任务状态？当前保持手动查询。
- 是否需要按任务编码模糊搜索？当前只支持状态/类型筛选。
