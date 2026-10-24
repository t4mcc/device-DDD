## 1. 类型与领域模型

- [x] 1.1 在 `TaskType` 增加 `OPEN_MAGAZINE`、`CLOSE_MAGAZINE`、`PICK_DISC`、`PLACE_DISC`、`EJECT_TRAY`、`RETRACT_TRAY`
- [x] 1.2 `Task` 只保留 `taskType` 一个类型字段，增加 `magazineId`
- [x] 1.3 新增 `Task.createDeviceAction(...)` 工厂，按任务类型校验盘匣/光盘/光驱/目标位置
- [x] 1.4 新增 `DeviceActionTaskCreatedEvent`，携带 taskId、businessSource、taskType、deviceId、magazineId、discId、driveId、targetLocation
- [ ] 1.5 补充 `TaskTest`：六个动作的创建、必填参数校验和事件字段

## 2. 持久化与迁移

- [x] 2.1 扩展 `TaskPO`：新增 `magazineId`
- [x] 2.2 扩展 `TaskConverter` 的 PO ↔ 聚合映射
- [x] 2.3 新增 Flyway `V39__device_action_task.sql`：`task` 增加 `magazine_id`（可空）
- [x] 2.4 确认 `TaskStatusViewPO` 不新增动作字段，动作直接使用 `taskType`

## 3. 应用层创建与执行

- [x] 3.1 新增 `CreateDeviceActionTaskCommand` 与 `CreateDeviceActionTaskUseCase` 接口
- [x] 3.2 实现 `CreateDeviceActionTaskUseCaseImpl`：生成/接收 taskId、创建任务、保存并发布创建事件
- [x] 3.3 新增 `DeviceActionTaskHandler`：加载 Task，按 `taskType` 调用对应手动用例
- [x] 3.4 处理器执行前获取设备锁，锁冲突时 `task.fail("DEVICE_LOCK_REJECTED", ...)`
- [x] 3.5 处理器成功时 `task.complete("SUCCESS")`，失败时 `task.fail(errorCode, reason)`，两种情况都释放锁
- [x] 3.6 `PICK_DISC` 由 `Disc.currentLocation` 解析盘匣/槽位，再构造 `PickDiscManualCommand`
- [x] 3.7 `PLACE_DISC`：有 `driveId` 时构造 DRIVE；否则复用现有 SLOT 原位归还，`targetLocation` 用于任务记录/校验
- [x] 3.8 `TaskDispatcher` 将六个单步 `TaskType` 路由到 `DeviceActionTaskHandler`

## 4. HTTP 与读模型

- [x] 4.1 在 `device-job-type` 新增 `DeviceActionTaskRequest`，包含 taskType、deviceId、magazineId、discId、driveId、targetColumn/layer/slot/discIndex
- [x] 4.2 `TaskController` 新增 `POST /api/tasks/device-action`，按任务类型校验请求并返回实际 `TaskResult`
- [x] 4.3 `TaskStatusViewListener` 订阅 `DeviceActionTaskCreatedEvent`，写入具体 `taskType` 和初始状态
- [x] 4.4 确认完成/失败投影复用 `TaskCompletedEvent` / `TaskFailedEvent`，任务台账可查单步动作结果

## 5. 前端页面

- [x] 5.1 `taskControl.ts` 新增 `createDeviceActionTaskApi`
- [x] 5.2 `deviceControl.ts` 增加单步动作任务的请求类型
- [x] 5.3 `useDrumAnimation.ts` 的拉开/关闭盘匣、弹出/收回抽片、取盘、放盘按钮改为调用任务接口
- [x] 5.4 任务创建成功后不本地伪造硬件结果，动画继续由 WebSocket 事件驱动
- [x] 5.5 任务失败时展示错误信息，不播放成功动画

## 6. 测试与验证

- [ ] 6.1 `CreateDeviceActionTaskUseCaseImplTest`：合法/缺参/非法任务类型
- [ ] 6.2 `DeviceActionTaskHandlerTest`：六种动作路由、锁冲突、成功、失败、释放锁
- [ ] 6.3 `TaskDispatcherRoutingTest`：单步动作路由
- [ ] 6.4 `TaskControllerTest`：请求校验、返回状态、错误信息
- [ ] 6.5 读模型投影测试：创建/成功/失败后的 `task_type` 和状态
- [ ] 6.6 运行 `.\mvnw.cmd -pl device-job-app -am clean test`
- [x] 6.7 运行 `openspec validate add-device-action-tasks`
