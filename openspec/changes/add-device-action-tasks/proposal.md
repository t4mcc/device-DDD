## Why

当前页面上的“拉开盘匣、关闭盘匣、弹出抽片、收回抽片、机械手取盘、机械手放盘”等按钮直接调用 `/api/devices/*`，只执行硬件动作，不生成 `Task` 业务请求单。操作员无法在任务台账中追溯“谁在什么时候请求了什么动作、结果如何”，这些单步动作也无法与刻录/扫描/移盘任务使用同一套状态、事件和审计视图。

## What Changes

- 扩展 `TaskType`：新增 `OPEN_MAGAZINE`、`CLOSE_MAGAZINE`、`PICK_DISC`、`PLACE_DISC`、`EJECT_TRAY`、`RETRACT_TRAY`；`Task` 只保留 `taskType` 一个类型字段。
- `Task` 增加目标盘匣字段，新增创建单步动作任务的工厂；任务仍记录设备、光盘、光驱、目标位置、状态、错误码和错误原因。
- 新增 `POST /api/tasks/device-action`：页面按钮提交单步动作请求，创建 `Task` 并发布 `DeviceActionTaskCreatedEvent`。
- `TaskDispatcher` 将六个单步 `TaskType` 路由到新的应用层 `DeviceActionTaskHandler`；处理器获取设备执行权，复用现有手动用例执行原子动作，成功/失败后收敛任务终态并释放执行权。
- 任务读模型以 `task_type` 记录具体动作，任务台账可以查询单步动作请求。
- 前端六个维护按钮改为调用任务接口；动画继续由 WebSocket 领域事件驱动，不新增轮询。
- `/api/devices/*` 保留为底层维护接口，不作为页面业务按钮的默认入口。

## Capabilities

### New Capabilities

- `device-action-task`: 单步设备动作的业务请求单创建、任务路由、执行、终态收敛与页面下发契约。

### Modified Capabilities

<!-- openspec/specs/ 当前为空，无既有主规格需要修改。 -->

## Impact

- `device-job-type`：新增 `DeviceActionTaskRequest`，扩展 `TaskType`。
- `device-job-domain`：扩展 `Task` 聚合和 `DeviceActionTaskCreatedEvent`，新增任务创建工厂。
- `device-job-case`：新增 `CreateDeviceActionTaskUseCase`、`DeviceActionTaskHandler`，扩展 `TaskDispatcher`。
- `device-job-trigger`：`TaskController` 新增 `/device-action` 端点。
- `device-job-infrastructure`：`TaskStatusViewListener` 投影动作类型；`TaskRepository` 持久化新增字段。
- `device-job-app`：新增 Flyway 迁移，扩展 `task` / `task_status_view`。
- `device-job-ui`：新增任务 API，六个维护按钮改为任务下发；保留现有 WebSocket 动画链路。
- 测试：任务工厂、创建用例、路由、处理器成功/失败/锁占用、控制器、读模型投影和前端接口。
