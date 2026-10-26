## 1. TaskSpec 与具体 Spec

- [x] 1.1 新增密封 `TaskSpec`，定义 `TaskType type()` 和 spec 资源访问约定
- [x] 1.2 新增 `BurnSpec`、`ScanSpec`、`MigrateSpec`、`MoveSpec`
- [x] 1.3 新增 `OpenMagazineSpec`、`CloseMagazineSpec`
- [x] 1.4 新增 `PickDiscSpec`、`PlaceDiscSpec`
- [x] 1.5 新增 `EjectTraySpec`、`RetractTraySpec`
- [x] 1.6 为可分配资源的 spec 提供 `assign(discId, driveId)`；非法资源组合在构造期拒绝

## 2. Task 聚合重构

- [x] 2.1 `Task` 删除平铺的 `taskType`、`magazineId`、`discId`、`driveId`、`targetLocation`
- [x] 2.2 `Task` 增加 `TaskSpec spec`，保留公共字段 `taskId`、`deviceId`、`status`、`errorCode`、`errorReason`
- [x] 2.3 `Task.getTaskType()` 改为委托 `spec.type()`
- [x] 2.4 新增 `TaskFactory`，重写 `createBurn/createScan/createMigrate/createMove/createDeviceAction`
- [x] 2.5 `assignDiscAndDrive` / `foundDiscAndDrive` 改为替换 spec，不修改平铺字段
- [x] 2.6 `start/complete/fail/cancel` 继续使用 `getTaskType()`，状态机保持 `PENDING → RUNNING → 终态`

## 3. 持久化转换

- [x] 3.1 `TaskConverter.toPO` 按具体 spec 写出 `task_type`、`disc_id`、`drive_id`、`magazine_id`、`target_*`
- [x] 3.2 `TaskConverter.toDomain` 按 `task_type` 构造对应 spec
- [x] 3.3 加载时拒绝非法列组合，不静默构造错误 spec
- [x] 3.4 确认 `task` 表结构与 Flyway 不需要新增字段

## 4. 路由与处理器

- [x] 4.1 `TaskDispatcher` 使用 `task.spec()` 读取资源并构建 `ProcessStartContext`
- [x] 4.2 `MoveTaskHandler` 只接受 `MoveSpec`，并从 spec 读取光盘/光驱
- [x] 4.3 `DeviceActionTaskHandler` 按具体单步 spec 构造手动命令
- [x] 4.4 `TaskTerminationPolicy` 从 spec 读取 drive，无光驱 spec 不释放光驱
- [x] 4.5 资源分配 policy 通过 `Task.assignDiscAndDrive` / `foundDiscAndDrive` 更新 spec

## 5. 文档与兼容

- [x] 5.1 更新 `AGENTS.md` 的 Task 领域模型说明
- [x] 5.2 确认 HTTP、领域事件、读模型和前端协议不变
- [x] 5.3 记录测试改造延后，不在本次修改测试文件

## 6. 验证

- [x] 6.1 运行 `.\mvnw.cmd -pl device-job-app -am -DskipTests compile`
- [x] 6.2 运行 `openspec validate introduce-task-spec`
