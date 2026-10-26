## 1. 策略契约

- [x] 1.1 新增 `TaskCreationStrategy`：`supports(TaskType)` + `create(TaskId, CreateTaskCommand)`
- [x] 1.2 新增 `TaskCreationStrategyRegistry`，按 `TaskType` 查找策略

## 2. 创建策略

- [x] 2.1 新增 BURN / SCAN / MIGRATE / MOVE 策略
- [x] 2.2 新增盘匣开/关策略
- [x] 2.3 新增取盘/放盘策略
- [x] 2.4 新增光驱弹出/收回策略
- [x] 2.5 新增转筒旋转/归位策略
- [x] 2.6 新增机械手移动/归位策略
- [x] 2.7 新增清机械手/光驱故障策略

## 3. 用例重构

- [x] 3.1 `CreateTaskUseCaseImpl` 删除 `createTask` if 链
- [x] 3.2 用例通过注册表获取策略并创建任务
- [x] 3.3 保留用例公共流程：ID、宿主设备、保存、事件、结果
- [x] 3.4 缺少策略时返回明确错误

## 4. 文档与验证

- [x] 4.1 更新 `AGENTS.md`
- [x] 4.2 确认 HTTP、DTO、调度器、执行器不变
- [x] 4.3 运行 `.\mvnw.cmd -pl device-job-app -am -DskipTests compile`
- [x] 4.4 运行 `openspec validate strategy-task-creation`
