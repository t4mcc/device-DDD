## Context

`CreateTaskUseCaseImpl` 为 16 个任务类型维护一条很长的 `if` 链。每新增任务类型都要修改用例，触发层已经按任务类型拆了端点，但用例层仍承担类型分发，扩展性差且容易漏改。

引入任务创建策略：每类任务一个创建策略，用例只负责公共生命周期（生成 ID、解析宿主设备、保存、发事件、返回结果）。

## Goals / Non-Goals

**Goals:**

- 删除 `CreateTaskUseCaseImpl` 中的任务类型 `if` 链。
- 每个 `TaskType` 一个 `TaskCreationStrategy`。
- 新增任务类型只增加策略，不修改创建用例。
- 保留统一 `CreateTaskUseCase.create(CreateTaskCommand)` 入口。
- 保留 `TaskFactory` 作为任务构造器。

**Non-Goals:**

- 不改变 HTTP 请求/响应和端点。
- 不改变 `TaskFactory` 的创建逻辑。
- 不改变调度器、执行器、任务状态机或读模型。
- 不修改测试；测试按当前约定延后。

## Decisions

### 决策 1：策略契约

```text
TaskCreationStrategy
  boolean supports(TaskType type)
  Task create(TaskId taskId, CreateTaskCommand command)
```

- 每个策略只负责把命令映射为对应 `TaskFactory` 方法。
- 策略不生成 ID，不保存任务，不发布事件。
- ID、宿主设备、保存/事件仍由用例统一处理。

### 决策 2：策略注册表

- `TaskCreationStrategyRegistry` 注入 `List<TaskCreationStrategy>`，构建 `EnumMap<TaskType, TaskCreationStrategy>`。
- 用例只调用 `registry.get(command.taskType())`。
- 找不到策略时抛出明确异常，不进入 if 链兜底。

### 决策 3：一个 TaskType 一个策略

新增：

- `BurnTaskCreationStrategy`
- `ScanTaskCreationStrategy`
- `MigrateTaskCreationStrategy`
- `MoveTaskCreationStrategy`
- `OpenMagazineTaskCreationStrategy`
- `CloseMagazineTaskCreationStrategy`
- `PickDiscTaskCreationStrategy`
- `PlaceDiscTaskCreationStrategy`
- `EjectTrayTaskCreationStrategy`
- `RetractTrayTaskCreationStrategy`
- `RotateDrumTaskCreationStrategy`
- `HomeDrumTaskCreationStrategy`
- `MoveRobotArmTaskCreationStrategy`
- `HomeRobotArmTaskCreationStrategy`
- `ClearRobotFaultTaskCreationStrategy`
- `ClearDriveFaultTaskCreationStrategy`

每个策略 `supports` 一个类型，并调用对应 `TaskFactory.createXxx`。

### 决策 4：用例只保留公共流程

`CreateTaskUseCaseImpl`：

1. 校验 taskType 非空
2. 生成 TaskId
3. 从注册表获取策略
4. 调用策略创建 Task
5. 解析宿主设备（deviceId 或 drive.deviceId）
6. 激活校验、保存、发布事件、返回 TaskResult

不再有任务类型判断。

### 决策 5：外部契约不变

- `TaskController` 的 16 个端点不变。
- `CreateTaskCommand` 不变。
- `TaskFactory` 不变。
- 前端和读模型不变。

## Risks / Trade-offs

- **[策略类数量增加]** → 每个类很薄，只负责类型→工厂方法映射；换来开闭原则。
- **[注册表漏注册]** → 启动时可校验所有 TaskType 都有策略；缺失时创建任务明确失败。
- **[双层结构（策略 + 工厂）]** → 策略负责应用层选择，工厂负责领域构造，职责不同；后续可评估合并。
- **[测试延后]** → 生产代码先编译通过，测试后续统一修正。

## Migration Plan

1. 新增策略接口、注册表和 16 个策略。
2. 重构 `CreateTaskUseCaseImpl` 使用注册表。
3. 删除 `createTask` if 链。
4. 保留 `TaskFactory`。
5. 回滚：恢复 if 链和删除策略；外部接口不变。

## Open Questions

- 是否在启动时校验 16 个 TaskType 都有策略？建议在注册表构造时检查并记录缺失。
- 策略是否应该直接构造 Task、取代 TaskFactory？当前保留工厂，避免本次范围扩大。
