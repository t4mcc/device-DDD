## Why

上一个变更为了让 UI 不计算资源 ID，新增了 `/api/ui/tasks/**` 位置接口。但 UI 的状态快照本来就带有 `magazineId`、`magazine.slots`（`slot:discId`）和 `robot.carryingDiscId`，UI 完全可以只做“快照数据 → 选中 ID”的查表，再调用同一套公开 ID 接口；再维护一套位置 DTO/控制器只会让同一任务出现两套契约。

## What Changes

- UI 改为调用 `/api/tasks/**`，从快照解析 `magazineId`/`discId` 后按 ID 提交任务。
- 删除 `/api/ui/tasks/**`、`UiTaskController`、`org.dxy.type.dto.task.ui` 请求 DTO 和 UI 专用 TS 类型。
- `CreateTaskCommand` 移除 `sourceLocation`；`TaskResourceResolver` 移除位置解析，只保留资源 ID 校验和“机械手携带盘片”兜底。
- UI 恢复纯数据查表：选中盘匣 → `magazineId`，选中盘位 → `discId`，机械手/光驱盘片 → `discId`；仍然没有 `can*` 守卫、按钮不禁用。
- 物理坐标只留在后端：后端按 ID 查数据库加载光盘/盘匣/光驱实体，读取 `column/layer/slot` 后通过 `DeviceExecution` 驱动 PLC；请求/响应都不携带坐标（`RotateDrum`/`MoveRobotArm` 这类直接机构命令除外，它们的目标本身就是机构位置）。
- 公开 `/api/tasks/**` 保持 ID-only，外部契约不受影响；删除仅内置 UI 使用的重复接口不构成对外 **BREAKING**。

## Capabilities

### New Capabilities

- `ui-id-task-binding`: UI 从设备快照解析选中资源 ID，并通过公开 ID 接口提交任务。
- `id-only-task-commands`: 创建任务命令与解析器只接受资源 ID，不保留位置字段或位置解析。

### Modified Capabilities

<!-- openspec/specs/ 当前为空，无既有主规格需要修改 -->

## Impact

- `device-job-ui`：`three-drum/useDrumAnimation.ts` 恢复快照 ID 查表；`taskControl.ts` 改回 `/api/tasks/**`；删除 `uiTaskControl.ts`。
- `device-job-trigger`：删除 `UiTaskController` 及其测试；`TaskController` 不变。
- `device-job-type`：删除 `dto/task/ui` 请求 DTO。
- `device-job-domain`：`CreateTaskCommand` 移除 `sourceLocation`。
- `device-job-case`：`TaskResourceResolver` 只保留显式 ID 校验与携带盘片兜底，更新对应测试。
- 文档/测试：公开请求契约测试保留；补充 UI 快照 ID 查表测试；`openspec validate`。
