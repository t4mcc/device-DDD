## 1. 领域与工厂

- [ ] 1.1 `Task.deviceId` 重命名为 `hostDeviceId`，补充整机设备注释
- [ ] 1.2 `Task.assignExecutor(...)` 重命名为 `assignHostDevice(...)`
- [ ] 1.3 `TaskFactory` 各创建方法的整机参数改为 `hostDeviceId`
- [ ] 1.4 更新 `TaskFactory` 中 `DeviceActionTaskCreatedEvent` 字段

## 2. 事件、命令与请求

- [ ] 2.1 `DeviceActionTaskCreatedEvent.deviceId` 重命名为 `hostDeviceId`
- [ ] 2.2 `CreateDeviceActionTaskCommand.deviceId` 重命名为 `hostDeviceId`
- [ ] 2.3 `DeviceActionTaskRequest.deviceId` 重命名为 `hostDeviceId`
- [ ] 2.4 `TaskController` 映射改为 `hostDeviceId`
- [ ] 2.5 创建用例保持从请求读取 `hostDeviceId`

## 3. 持久化

- [ ] 3.1 `TaskPO.deviceId` 重命名为 `hostDeviceId`
- [ ] 3.2 `TaskConverter` 读写改为 `hostDeviceId`
- [ ] 3.3 新增 Flyway `V41__rename_task_host_device_id.sql`，将 `task.device_id` 改为 `host_device_id`
- [ ] 3.4 确认旧数据保留原值、无回填

## 4. 应用层处理器

- [ ] 4.1 `TaskDispatcher` 读取 `task.getHostDeviceId()`
- [ ] 4.2 `MoveTaskHandler` 读取 `task.getHostDeviceId()`
- [ ] 4.3 `DeviceActionTaskHandler` 读取 `task.getHostDeviceId()`
- [ ] 4.4 检查创建用例调用 `assignHostDevice(...)`

## 5. 前端与文档

- [ ] 5.1 前端单步动作参数由 `deviceId` 改为 `hostDeviceId`
- [ ] 5.2 更新 `AGENTS.md` 的 Task 字段说明
- [ ] 5.3 标记单步动作请求字段为 **BREAKING**

## 6. 验证

- [ ] 6.1 运行 `.\mvnw.cmd -pl device-job-app -am -DskipTests compile`
- [ ] 6.2 运行 `openspec validate rename-task-host-device-id`
