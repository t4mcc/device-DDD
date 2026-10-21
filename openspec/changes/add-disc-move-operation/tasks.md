## 1. 请求与命令

- [x] 1.1 `MoveTaskRequest` 只保留 `discId` + `targetDriveId`
- [x] 1.2 `CreateMoveTaskCommand` 只保留 `discId` + `targetDriveId`
- [x] 1.3 `Task.createMove(taskId, businessSource, discId, targetDriveId)` 直接写入 `discId` / `driveId`，并校验非空
- [x] 1.4 `CreateTaskUseCaseImpl.createMove` 生成 `taskId`，`businessSource` 使用默认值 `MANUAL`

## 2. 应用层

- [x] 2.1 `TaskDispatcher` 直接按 `task.discId` 加载光盘，用 `currentLocation` 解析源槽位；装盘时 `homeLocation = null`
- [x] 2.2 `MoveSaga.buildPlan` 校验 LOAD 前置条件（目标光驱存在、空闲、源盘在库），失败返回明确错误码
- [x] 2.3 确认 `MoveSaga` 的 `EJECT_TRAY / PLACE_DISC / RETRACT_TRAY` 完成事件均能推进 LOAD 计划

## 3. HTTP

- [x] 3.1 `TaskController#createMove` 只映射 `discId` + `targetDriveId`，缺失任一 ID 时拒绝
- [x] 3.2 单测验证：请求只含两个 ID 时生成命令；缺 ID 时不创建任务

## 4. 前端

- [x] 4.1 从快照 `magazines[].slots` 解析"列-层-匣-盘位 → discId"映射
- [x] 4.2 `moveDiscToDrive()` 只发送 `{ discId, targetDriveId }`
- [x] 4.3 按钮禁用条件：加载中、机械手非空闲、机械手已携带光盘、选中光驱已占用、源盘位无盘
- [x] 4.4 确认移盘动画完全由 WebSocket `event` 驱动，不新增轮询或本地模拟

## 5. 测试

- [x] 5.1 `TaskTest` 改为 `discId + targetDriveId`，覆盖缺失参数异常
- [x] 5.2 `CreateTaskUseCaseImplTest` 改为 `discId + targetDriveId`，校验任务落库字段
- [x] 5.3 `TaskControllerTest` 改为两个 ID，覆盖缺失 ID 拒绝
- [x] 5.4 `MoveSagaTest`：LOAD 成功路径逐事件推进至完成；目标光驱占用时任务失败并触发补偿
- [x] 5.5 `DiscMovePlannerTest`：LOAD 序列包含 `OPEN_SOURCE → PICK_DISC → CLOSE_SOURCE → CARRY_TO_TARGET → EJECT_TRAY → PLACE_DISC → RETRACT_TRAY`，并按对位情况增删 `ROTATE_TO_SOURCE`

## 6. 文档与验证

- [x] 6.1 更新接口文档：`/api/tasks/move` 请求为 `{ discId, targetDriveId }`，说明 taskId 由后端生成
- [x] 6.2 运行 `.\mvnw.cmd -pl device-job-app -am clean test-compile` 与 `.\mvnw.cmd -pl device-job-trigger -am test`
- [x] 6.3 运行前端 `npx vite build --mode development`，确认本改动无构建错误
- [x] 6.5 three-drum 增加"激活设备"按钮（调用 `/api/devices/activate`，不创建任务），并在状态区显示激活状态
- [ ] 6.4 后端重启后，按"选盘 → 选光驱 → 一键移盘"跑完整序列并观察 WS 动画
