## 1. 统一调度契约

- [x] 1.1 新增 `TaskExecutor`：`supports(TaskType)` + `execute(Task)`
- [x] 1.2 新增 `TaskExecutorRegistry`，按 `TaskType` 选择执行器
- [x] 1.3 新增 `TaskScheduler`：领取 PENDING 任务、串行调度宿主设备、标记 RUNNING、调用执行器
- [x] 1.4 调度触发改为任务创建/终态事件 + 启动恢复

## 2. 单步与 MOVE 执行器

- [x] 2.1 新增六个设备动作 `TaskExecutor`，复用 `DeviceActionTaskHandler` 的锁与手动用例调用
- [x] 2.2 将 `MoveTaskHandler` 包装为 `MoveTaskExecutor`
- [x] 2.3 删除 `TaskDispatcher` 及其任务类别分支
- [x] 2.4 所有执行器统一通过 Task 状态收敛终态

## 3. 多步骤执行器

- [x] 3.1 将 BURN / SCAN / MIGRATE 包装为 `TaskExecutor`
- [x] 3.2 保留现有 actions 作为执行器内部步骤实现
- [x] 3.3 `process_instance` 作为执行器内部状态，不再作为任务分类
- [x] 3.4 任务终态统一写 `Task`

## 4. 恢复、锁与读模型

- [x] 4.1 `TaskScheduler` 启动时重新排队 PENDING 任务；`ProcessRecovery` 恢复运行中实例
- [x] 4.2 `inFlightAction` 非空的任务继续转人工处理
- [x] 4.3 调度器按宿主设备串行（`hasRunning`），执行器保留物理设备锁
- [x] 4.4 任务读模型继续使用统一 `task_type`，不暴露类别

## 5. 清理与文档

- [x] 5.1 删除 `TaskDispatcher` 和专用调度入口，保留统一 `TaskScheduler`
- [x] 5.2 更新 `AGENTS.md`
- [x] 5.3 确认 HTTP、事件、读模型和前端协议不变
- [x] 5.4 记录测试改造延后，不修改测试文件

## 6. 验证

- [x] 6.1 运行 `.\mvnw.cmd -pl device-job-app -am -DskipTests compile`
- [x] 6.2 运行 `openspec validate unify-task-scheduling`
