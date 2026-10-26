## 1. 任务类型与 Spec

- [x] 1.1 `TaskType` 增加 `ROTATE_DRUM`、`HOME_DRUM`、`MOVE_ROBOT_ARM`、`HOME_ROBOT_ARM`、`CLEAR_ROBOT_FAULT`、`CLEAR_DRIVE_FAULT`
- [x] 1.2 新增 `RotateDrumSpec`（目标列）
- [x] 1.3 新增 `HomeDrumSpec`
- [x] 1.4 新增 `MoveRobotArmSpec`（层、槽位）
- [x] 1.5 新增 `HomeRobotArmSpec`
- [x] 1.6 新增 `ClearRobotFaultSpec`
- [x] 1.7 新增 `ClearDriveFaultSpec`（光驱 ID）

## 2. 工厂与命令

- [x] 2.1 `TaskFactory` 增加六个创建方法
- [x] 2.2 `CreateTaskUseCaseImpl` 增加六个 TaskType 的创建分支
- [x] 2.3 `DeviceActionTaskRequest` 复用 `targetColumn` / `targetLayer` / `targetSlot` / `driveId`
- [x] 2.4 `TaskController` 增加六个类型的目标参数校验

## 3. 执行器

- [x] 3.1 新增 `RotateDrumTaskExecutor`，调用 `RotateDrumUseCase`
- [x] 3.2 新增 `HomeDrumTaskExecutor`，调用 `HomeDrumUseCase`
- [x] 3.3 新增 `MoveRobotArmTaskExecutor`，调用 `MoveRobotArmUseCase`
- [x] 3.4 新增 `HomeRobotArmTaskExecutor`，调用 `HomeRobotArmUseCase`
- [x] 3.5 新增 `ClearRobotFaultTaskExecutor`，调用 `ClearRobotFaultUseCase`
- [x] 3.6 新增 `ClearDriveFaultTaskExecutor`，调用 `ClearDriveFaultUseCase`

## 4. 控制器清理

- [x] 4.1 删除 `DeviceController` 的转筒旋转/归位接口
- [x] 4.2 删除 `DeviceController` 的机械手移动/归位/清故障接口
- [x] 4.3 删除 `DeviceController` 的光驱清故障接口
- [x] 4.4 只保留 `register`、`activate` 和查询
- [x] 4.5 清理不再使用的 use case 字段和导入

## 5. 前端

- [x] 5.1 转筒旋转/归位按钮改走任务 API
- [x] 5.2 机械手移动/归位按钮改走任务 API
- [x] 5.3 清机械手/光驱故障按钮改走任务 API
- [x] 5.4 保留注册、激活同步调用

## 6. 文档与验证

- [x] 6.1 更新 `AGENTS.md`
- [x] 6.2 记录同步控制接口为 BREAKING
- [x] 6.3 运行 `.\mvnw.cmd -pl device-job-app -am -DskipTests compile`
- [x] 6.4 运行 `openspec validate unify-device-control-tasks`
