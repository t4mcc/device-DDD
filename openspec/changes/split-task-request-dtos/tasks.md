## 1. 任务请求 DTO

- [x] 1.1 新增 `BurnTaskRequest`、`ScanTaskRequest`、`MigrateTaskRequest`
- [x] 1.2 保留/调整 `MoveTaskRequest`
- [x] 1.3 新增 `OpenMagazineTaskRequest`、`CloseMagazineTaskRequest`
- [x] 1.4 新增 `PickDiscTaskRequest`、`PlaceDiscTaskRequest`
- [x] 1.5 新增 `EjectTrayTaskRequest`、`RetractTrayTaskRequest`
- [x] 1.6 新增 `RotateDrumTaskRequest`、`HomeDrumTaskRequest`
- [x] 1.7 新增 `MoveRobotArmTaskRequest`、`HomeRobotArmTaskRequest`
- [x] 1.8 新增 `ClearRobotFaultTaskRequest`、`ClearDriveFaultTaskRequest`
- [x] 1.9 删除 `DeviceActionTaskRequest` 和通用 `CreateTaskRequest`

## 2. 任务端点

- [x] 2.1 `TaskController` 拆出 16 个创建端点
- [x] 2.2 每个端点只映射自己的 DTO 到 `CreateTaskCommand`
- [x] 2.3 删除 `/device-action` 端点和 `validateDeviceAction`
- [x] 2.4 保留取消、光盘恢复、告警确认接口

## 3. 前端任务 API

- [x] 3.1 `taskControl.ts` 为每种任务增加 API 方法
- [x] 3.2 `deviceControl.ts` 增加对应任务请求类型
- [x] 3.3 设备控制按钮改为调用对应任务 API
- [x] 3.4 删除 `createDeviceActionTaskApi`

## 4. 文档与验证

- [x] 4.1 更新 `AGENTS.md`
- [x] 4.2 标记 `/device-action` 删除为 **BREAKING**
- [x] 4.3 运行 `.\mvnw.cmd -pl device-job-app -am -DskipTests compile`
- [x] 4.4 运行 `openspec validate split-task-request-dtos`
