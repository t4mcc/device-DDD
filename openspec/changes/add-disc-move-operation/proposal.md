## Why

现有 `MoveSaga` / `DiscMovePlanner` 已实现"从盘匣取盘、关上盘匣、移动到目标、放入目标"的完整动作序列，但装盘入口要求调用方传 `taskId`、`businessSource`、源槽位坐标等多重信息，且 `MOVE` 任务无法携带目标光驱，导致 `planLoad` 分支不可达。装盘请求应只表达业务意图：**移动哪张盘（discId）到哪个光驱（driveId）**；任务 ID、业务来源、源槽位都应由后端生成或从光盘台账解析。

## What Changes

- `MoveTaskRequest` 只保留 `discId` 与 `targetDriveId`；`taskId` 由用例生成，`businessSource` 使用后端默认值。
- `CreateMoveTaskCommand` 只保留 `discId` 与 `targetDriveId`。
- `Task.createMove(taskId, businessSource, discId, targetDriveId)` 直接写入 `discId` / `driveId`，并校验二者非空。
- `TaskDispatcher` 不再依赖请求中的源坐标：按 `task.discId` 加载光盘，用 `disc.currentLocation` 解析源槽位；装盘时 `homeLocation = null`。
- `MoveSaga` 复用现有 `DiscMovePlanner.planLoad`，动作顺序固定为：转筒对位（如需）→ 盘匣弹出 → 取盘 → 盘匣关闭 → 机械手移至光驱 → 光驱弹出 → 机械手放盘 → 光驱关闭。
- `POST /api/tasks/move` 请求体改为 `{ "discId": 10, "targetDriveId": 1 }`，返回现有 `TaskResult`。
- three-drum 页面从快照的 `magazines[].slots` 解析选中盘位的 `discId`，点击"一键移盘"时只发送 `discId + targetDriveId`；动画继续由 WebSocket 事件驱动。
- **BREAKING**：`/api/tasks/move` 不再接受源/目标槽位坐标与 `businessSource`；如后续仍需库内槽位 → 槽位移库，应另建入口，不复用本接口。

## Capabilities

### New Capabilities
- `disc-move-operation`: 一键移盘（装盘）能力：以 `discId + targetDriveId` 触发、后端生成任务并解析源位置、动作序列编排、台账/事件同步、失败补偿与前端入口。

### Modified Capabilities
<!-- openspec/specs/ 为空，无既有能力需要修改。 -->

## Impact

- `device-job-type`：`MoveTaskRequest` 只保留 `discId` / `targetDriveId`。
- `device-job-domain`：`CreateMoveTaskCommand`、`Task.createMove`、`MoveTaskCreatedEvent`。
- `device-job-case`：`CreateTaskUseCaseImpl`、`TaskDispatcher`、`MoveSaga`（LOAD 路径校验与目标解析）。
- `device-job-trigger`：`TaskController#createMove` 只映射两个 ID 并校验非空。
- `device-job-ui`：`three-drum` 从 `magazines[].slots` 解析 `discId`；`useDrumAnimation.ts` 只发送 `{ discId, targetDriveId }`。
- 测试：`TaskTest`、`CreateTaskUseCaseImplTest`、`TaskControllerTest`、`MoveSagaTest`、`DiscMovePlannerTest`。
- 无数据库变更；`task.disc_id` / `task.drive_id` 列已存在。
