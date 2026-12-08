## 1. 后端任务查询

- [x] 1.1 新增 `TaskVO`：任务 ID、编码、类型、状态、设备、光盘、光驱、盘匣、逻辑盘、文件、错误信息与时间
- [x] 1.2 新增 `TaskPageVO`、`TaskSummaryVO`、`TaskDetailVO`
- [x] 1.3 新增 `TaskQueryService.list(status, taskType, page, size)`：读取 `task` 表，按创建时间与 ID 倒序分页
- [x] 1.4 在 `TaskQueryService` 实现 `summary()`：统计总数与五种任务状态数量
- [x] 1.5 在 `TaskQueryService` 实现 `detail(taskId)`：组合任务与 `ProcessQueryService.findByTaskId`
- [x] 1.6 新增任务查询 Controller：`GET /api/tasks`、`GET /api/tasks/summary`、`GET /api/tasks/{taskId}`
- [x] 1.7 为查询参数增加枚举、页码、页大小校验，并统一返回明确错误
- [x] 1.8 新增 Flyway 迁移，为 `task` 增加 `(status, create_time)`、`(task_type, create_time)`、`(create_time, id)` 索引

## 2. 前端 API 与类型

- [x] 2.1 新增任务查询类型：`TaskVO`、`TaskPage`、`TaskSummary`、`TaskDetail`、`TaskProcess`
- [x] 2.2 在 `taskControl.ts` 新增 `getTaskListApi`、`getTaskSummaryApi`、`getTaskDetailApi`
- [x] 2.3 删除 `system.ts` 中的 `getTaskList*`、`getTaskGroup*` 任务接口
- [x] 2.4 删除 `System.Task.ResTask` 与 `System.TaskGroup` 类型及页面引用
- [x] 2.5 确认任务查询统一走 `/devicejob` 代理的 `/api/tasks` 路径

## 3. 任务列表页

- [x] 3.1 顶部统计改为调用 `getTaskSummaryApi`，展示总数与五种状态
- [x] 3.2 状态筛选选项改为 `PENDING/RUNNING/SUCCESS/FAILED/CANCELLED`
- [x] 3.3 类型筛选覆盖当前 `TaskType` 枚举，并提供中文标签
- [x] 3.4 查询与重置按钮携带筛选条件重新请求第 1 页
- [x] 3.5 增加分页控件，默认 20 条/页，翻页保持筛选条件
- [x] 3.6 表格列改为任务编码、类型、状态、设备、光盘/光驱、创建时间与操作
- [x] 3.7 展开行改为懒加载并展示流程记录，移除虚构子任务与 `stepCode`
- [x] 3.8 增加加载态、空态、查询失败提示与时间格式化

## 4. 任务详情弹窗

- [x] 4.1 打开详情时调用 `getTaskDetailApi(taskId)`，不再直接复用列表行
- [x] 4.2 展示任务编码、类型、状态、设备、光盘、光驱、逻辑盘与时间
- [x] 4.3 展示 `errorCode` 与 `errorReason`
- [x] 4.4 展示流程记录列表，并处理无流程与详情不存在场景

## 5. 验证

- [x] 5.1 为 `TaskQueryService` 增加筛选、分页、汇总与详情测试
- [x] 5.2 为任务查询 Controller 增加参数校验与返回结构测试
- [x] 5.3 运行 `.\mvnw.cmd -pl device-job-app -am -DskipTests clean compile`
- [x] 5.4 运行 `pnpm run type:check`，确认任务相关文件无类型错误（仓库存在与本变更无关的历史类型错误）
- [x] 5.5 对变更涉及的前端文件运行 ESLint 并修复格式问题
- [x] 5.6 启动后端验证任务列表、筛选、分页、汇总与详情接口；UI 运行需后端 8081 可用后联调
- [x] 5.7 运行 `openspec.cmd validate wire-task-ui-to-task-table --strict`
