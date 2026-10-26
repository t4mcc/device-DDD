## Context

`separate-ui-task-api` 为了让 UI 继续提交坐标，新增了 `/api/ui/tasks/**`、`UiTaskController` 和 `dto/task/ui`。但设备快照已经包含 UI 需要的全部资源 ID：

- `magazines[].magazineId`、`columnNo`、`layerNo`、`slots`（`slot:discId,...`）
- `robots[].carryingDiscId`
- `drives[].driveId`、`currentDiscId`

因此 UI 不需要第二套位置契约：它只需要把“当前选中位置”查表成 ID，然后调用公开的 `/api/tasks/**`。本变更删除重复的 UI API，并把任务命令收敛回 ID-only。

## Goals / Non-Goals

**Goals:**

- UI 通过 `/api/tasks/**` 按 ID 提交任务；位置只在 UI 内部用于查表。
- 删除 `/api/ui/tasks/**`、UI 请求 DTO、UI 控制器及其测试。
- `CreateTaskCommand` 与 `TaskResourceResolver` 不再包含位置字段/位置解析。
- 保留“按钮永不禁用、前端无 `can*` 规则”的现有行为。

**Non-Goals:**

- 不改变公开 `/api/tasks/**` 的 ID-only 契约。
- 不改变任务调度、状态机、WebSocket 协议。
- 不为 UI 引入新的后端查询接口。
- 不保证快照未到达时 ID 可用；这种情况由后端返回失败。

## Decisions

### 1. UI 用快照建立 ID 查表

在 `useDrumAnimation.ts` 的 `applySnapshot` 中维护三个纯查表：

- `magazineIds`：按 `columnNo/layerNo` 分组，组内按 `magazineId` 排序，索引即 `selectedSlot`；用 `${column}-${layer}-${slot}` 作为 key。
- `slotDiscIds`：解析每个盘匣的 `slots`（`slot:discId`），key 为 `${column}-${layer}-${slot}-${discIndex-1}`。
- `carriedDiscId`：取 `robots` 中非空的 `carryingDiscId`，并由 `DISC_PICKED/DISC_PLACED` 事件更新。

这些是“快照数据 → 请求字段”的映射，不参与允许/禁止判断。

### 2. UI 命令恢复 ID 请求

| 操作 | UI 发送 |
|------|---------|
| 开/关盘匣 | `deviceId, magazineId` |
| 取盘 | `deviceId, discId` |
| 一键移盘 / 刻录 | `discId, targetDriveId` |
| 交盘 | `deviceId, discId, driveId`（`discId` 取携带盘片） |
| 还盘 | `deviceId, discId`（`driveId` 为空） |

查表为空时仍发送请求（`discId`/`magazineId` 为 `undefined`），由后端返回“光盘/盘匣不存在”等错误，不在 UI 做前置拦截。

### 3. 删除重复的 UI API

删除：
- `UiTaskController`
- `org.dxy.type.dto.task.ui.*`
- `device-job-ui/src/api/interface/uiTaskControl.ts`
- `UiTaskControllerTest`

`TaskController` 与公开 DTO 不变；`taskControl.ts` 的创建任务接口从 `/api/ui/tasks/**` 改回 `/api/tasks/**`。

### 4. 任务命令与解析器收敛为 ID-only

- `CreateTaskCommand` 删除 `sourceLocation`。
- `TaskResourceResolver` 删除 `resolveMagazine` 的位置分支、`resolveDisc` 的位置解析和 `source()`。
- 保留：显式 `magazineId`/`discId`/`driveId` 存在性校验；`PLACE_DISC` 在 `discId` 缺失时从 `device.getRobot().getCarryingDiscId()` 补全（这是设备状态，不是坐标）。
- `TaskController` 无需改动（已经是 ID-only）。

### 5. UI 仍无任务规则

`taskControl.ts` 只做 HTTP 调用；`useDrumAnimation.ts` 只保留查表、动画和视图选择。所有按钮没有 `disabled`，失败后仍可继续点击。

### 6. 数据与职责边界：快照/ID → DB → PLC

- **UI**：渲染整体设备快照（`layout`、盘匣/光盘/光驱/机械手状态），`column/layer/slot` 只用于画面排布和选中态；提交任务时只带资源 ID。
- **后端应用层**：`CreateTaskUseCase` 按 `discId`/`magazineId`/`driveId` 从 `DiscRepository`/`MagazineRepository`/`DriveRepository` 加载实体；`TaskResourceResolver` 只校验 ID 与携带盘片。
- **后端执行层**：`DiscActionTaskHandler`/`MoveTaskHandler`/流程动作从实体读取 `column/layer/slot`，再调用 `DeviceExecution` 驱动 PLC；坐标不跨 API 边界。
- **例外**：`RotateDrum`、`MoveRobotArm` 这类直接机构命令没有对应资源 ID，请求本身就是机构位置，保持 `column/layer/slot`。

这保证 UI 的排布方式变化不影响请求结构，PLC 坐标始终由数据库实体决定。

## Risks / Trade-offs

- 快照滞后时查表可能为空 → 后端返回失败是预期行为；UI 不缓存旧位置做猜测。
- 盘匣顺序依赖 `columnNo/layerNo` 分组 + `magazineId` 排序 → 若后端播种顺序变化，查表仍按快照真实 ID，不依赖固定公式。
- 删除 UI API 后外部若误用 `/api/ui/tasks/**` 会 404 → 该接口从未作为对外契约，且仅在本次未发布变更中存在。
- UI 查表逻辑增加少量代码，但比维护第二套控制器/DTO 更可控。

## Migration Plan

1. 前端先切回 `/api/tasks/**`，ID 查表随快照生效。
2. 后端删除 `/api/ui/tasks/**` 与 UI DTO/控制器。
3. 回滚前端即可恢复位置接口；公开接口始终未变。

## Open Questions

- 快照未到达时是否需要在 UI 显示“状态未同步”提示（当前只展示后端错误）。
- 盘匣 `slots` 的槽位编号是否始终为 1 基；若不是，需要在查表处兼容。
