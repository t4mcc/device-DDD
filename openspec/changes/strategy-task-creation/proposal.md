## Why

`CreateTaskUseCaseImpl` 目前用一长串 `if (taskType == ...)` 创建不同任务。每新增一个任务类型都要修改用例，违反开闭原则；触发层已经按任务类型拆分端点，用例层却仍在做类型分支。

用策略模式把“某类任务如何创建”放到独立策略中，由注册表按 `TaskType` 选择。

## What Changes

- 新增 `TaskCreationStrategy` 契约：`supports(TaskType)` + `create(TaskId, CreateTaskCommand)`。
- 为每个 `TaskType` 增加创建策略：
  - BURN / SCAN / MIGRATE / MOVE
  - 12 个设备动作任务
- 新增 `TaskCreationStrategyRegistry`，按 `TaskType` 选择策略。
- `CreateTaskUseCaseImpl` 不再有任务类型 if 链；只负责生成 ID、解析宿主设备、保存/发布事件和返回结果。
- `TaskFactory` 保留为底层任务构造器，策略委托它创建 Task。
- 新增任务类型时只需增加一个策略，不修改创建用例。
- 不改变 HTTP 请求/响应、任务调度、执行器或读模型。

## Capabilities

### New Capabilities

- `task-creation-strategy`: 按 TaskType 选择任务创建策略，用例层不再做类型分支。

### Modified Capabilities

<!-- openspec/specs/ 当前为空，无既有主规格需要修改。 -->

## Impact

- `device-job-case`：新增策略接口、注册表和 16 个策略；重构 `CreateTaskUseCaseImpl`。
- `device-job-domain`：`TaskFactory` 保持，不改变创建契约。
- `device-job-trigger`：无变化。
- `device-job-ui`：无变化。
- 测试：按当前约定暂不修改测试，后续再补策略路由和新增类型测试。
