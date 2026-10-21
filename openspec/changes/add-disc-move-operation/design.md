## Context

`MoveSaga` 已是事件驱动、可持久化恢复的移盘编排器，`DiscMovePlanner` 已提供 `planLoad`（槽位 → 光驱）与 `planMove`（槽位 → 槽位）。当前缺口在入口：

- 装盘请求要求调用方提供 `taskId`、`businessSource`、源槽位坐标，信息冗余；
- `Task.createMove` 不携带 `discId` / `driveId`，`TaskDispatcher` 只能随机挑一张可用盘；
- `MoveSaga.buildPlan` 因此永远走 `planMove`，`planLoad` 不可达。

本次把入口收敛为"光盘 + 目标光驱"，其余信息由后端生成/解析。

## Goals / Non-Goals

**Goals:**

- `POST /api/tasks/move` 只接收 `{ discId, targetDriveId }`。
- 后端生成 `taskId`，使用默认 `businessSource`，按 `discId` 从光盘台账解析源槽位。
- 走现有 `planLoad`：转筒对位（如需）→ 盘匣弹出 → 取盘 → 盘匣关闭 → 机械手移至光驱 → 光驱弹出 → 放盘 → 光驱关闭。
- 复用 `MoveSaga` 的完成事件推进、`saga_state` 持久化、失败补偿与重启恢复。
- three-drum 页面一键移盘只发送两个 ID，动画由 WebSocket 事件驱动。

**Non-Goals:**

- 不新增同步的"一把梭"手动移盘用例；编排仍由 Saga 承担。
- 不新增 `TaskType.LOAD`；`MOVE` 的任务语义不变。
- 本次不保留 `/api/tasks/move` 的槽位 → 槽位移库能力；如需要，后续另建入口。
- 不改变光驱内部动作时序（`CARRY_TO_TARGET` 在 `EJECT_TRAY` 之前）。
- 不做数据库结构变更。

## Decisions

### 决策 1：请求只保留 `discId + targetDriveId`

- **选择**：`MoveTaskRequest(Long discId, Long targetDriveId)`；`taskId` 由 `IdGenerator` 生成，`businessSource` 使用 `"MANUAL"`。
- **理由**：调用方只掌握业务意图；源槽位是光盘台账的事实，不应由前端重复提供，避免前后端位置不一致。
- **备选**：保留源槽位坐标。放弃，因为 `discId` 已能唯一定位光盘，坐标冗余且易与台账漂移。

### 决策 2：`Task.createMove` 直接写入 `discId` / `driveId`

- **选择**：`Task.createMove(TaskId, String businessSource, DiscId, DriveId)`；`discId`、`targetDriveId` 均非空校验。
- **理由**：`Task` 已有 `discId` / `driveId` 字段；创建时写入后，`TaskDispatcher` 无需再从事件载荷猜测资源。
- **备选**：继续通过 `MoveTaskCreatedEvent.sourceLocation` 传源坐标。放弃，因为任务落库后应以 `Task.discId` 为准。

### 决策 3：`TaskDispatcher` 从光盘当前位置解析源槽位

- **选择**：`disc = discRepository.getById(task.discId)`；`sourceLocation = positionOf(disc.currentLocation)`；`homeLocation = null`（装盘）。
- **理由**：源位置是台账事实；`DiscLocation.InMagazineSlot` 已能解析到盘匣坐标。
- **备选**：请求传源坐标。放弃，理由同上。

### 决策 4：前端从快照解析 `discId`

- **选择**：`applySnapshot` 解析 `magazines[].slots`（格式 `槽位:光盘ID`），建立"列-层-匣-盘位 → discId"映射；按钮发送选中盘位的 `discId`。
- **理由**：快照已包含所需信息，无需新增查询接口；同时可复用该映射做"源盘位无盘"禁用判断。
- **备选**：请求传列/层/匣/盘位。放弃，与决策 1 冲突。

### 决策 5：接口兼容性

- **选择**：`/api/tasks/move` 改为只接受两个 ID，属 **BREAKING**。
- **理由**：该接口此前未被前端使用；本次一次性收敛语义，避免两套参数并存。
- **备选**：新增 `/api/tasks/load` 并保留旧 `/move`。放弃，当前无槽位移库调用方，保留旧接口会增加维护面。

### 决策 6：测试策略

- `TaskTest`：`createMove` 写入 `discId` / `driveId`，缺失参数抛异常。
- `CreateTaskUseCaseImplTest`：任务落库后 `discId` / `driveId` 正确。
- `TaskControllerTest`：只映射两个 ID；缺失任一 ID 拒绝。
- `MoveSagaTest`：LOAD 成功路径 + 目标光驱占用失败。
- `DiscMovePlannerTest`：LOAD 序列（含/不含 `ROTATE_TO_SOURCE`）。

## Risks / Trade-offs

- **[BREAKING：旧 `/api/tasks/move` 调用方]** → 当前仅前端新入口使用；如需兼容，可临时保留旧 DTO 映射到新命令，但本次不做。
- **[discId 对应光盘不在库]** → `DiscMovePlanner` 校验 `disc.isInLibrary()`，规划期失败，不触发硬件。
- **[目标光驱已有盘]** → `planLoad` 校验 `currentDiscId == null`；失败走补偿并置任务 FAILED。
- **[源槽位与 `discId` 不一致]** → 以 `disc.currentLocation` 为准；若光盘已被取走则规划失败，避免误动其他盘。
- **[动作中途失败]** → 依赖现有 `CompensationPolicy`；补偿失败置 `MANUAL_REQUIRED`。
- **[CARRY_TO_TARGET 先于 EJECT_TRAY]** → 机械手在光驱前等待抽片弹出；若真实硬件要求先弹片，可在 `planLoad` 中交换两步。

## Migration Plan

1. 后端：新请求只接受 `discId + targetDriveId`；旧字段不再解析。
2. 前端：一键移盘改为从快照解析 `discId`。
3. 无数据库迁移。
4. 回滚：恢复旧 `MoveTaskRequest` 与 `/move` 映射；已创建的 LOAD 任务仍可被 `MoveSagaRecovery` 恢复。

## Open Questions

- 是否还需要"库内槽位 → 槽位"移库入口？当前不提供；如需要，建议新增 `POST /api/tasks/relocate`，与本接口分离。
- 真实硬件是否要求"先弹片、再移动机械手"？若要求，仅需调整 `DiscMovePlanner.planLoad` 的步骤顺序。
