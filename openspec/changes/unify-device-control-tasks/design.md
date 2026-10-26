## Context

`DeviceController` 仍保留旋转、归位、机械手移动、清故障等同步控制接口；`TaskController` 已经有六个设备动作任务。两者对同一类操作提供了两套入口：

- 同步：直接调用手动用例，HTTP 返回硬件结果。
- 异步：创建 `DEVICE_ACTION` 类任务，由统一调度器执行。

这造成前端和调用方需要区分“同步控制”和“任务控制”。本次把所有设备控制统一为任务；只有设备注册、激活、查询保持同步。

## Goals / Non-Goals

**Goals:**

- 所有设备控制动作统一通过创建任务异步执行。
- `DeviceController` 只保留注册和激活；查询保持在 `DeviceQueryController`。
- 补齐尚未任务化的六个动作：旋转转筒、转筒归位、机械手移动、机械手归位、清机械手故障、清光驱故障。
- 前端所有设备控制按钮统一走任务 API。
- 复用现有手动用例，不复制硬件调用。

**Non-Goals:**

- 不改变设备注册、激活、查询接口。
- 不改变任务调度、执行器和 WebSocket 机制。
- 不新增独立控制端点（继续使用 `/api/tasks/device-action`）。
- 不修改测试；测试按当前约定延后。

## Decisions

### 决策 1：扩展 `TaskType` 覆盖剩余设备控制

新增：

- `ROTATE_DRUM`
- `HOME_DRUM`
- `MOVE_ROBOT_ARM`
- `HOME_ROBOT_ARM`
- `CLEAR_ROBOT_FAULT`
- `CLEAR_DRIVE_FAULT`

每个类型对应一个 spec：

- `RotateDrumSpec`：目标列
- `HomeDrumSpec`：无参数
- `MoveRobotArmSpec`：目标层、槽位
- `HomeRobotArmSpec`：无参数
- `ClearRobotFaultSpec`：无参数
- `ClearDriveFaultSpec`：光驱 ID

`Task` 仍然只持有公共字段和 `TaskSpec`，不新增平铺资源字段。

### 决策 2：统一请求仍为 `/api/tasks/device-action`

- `DeviceActionTaskRequest` 复用现有 `targetColumn` / `targetLayer` / `targetSlot` / `driveId` 字段。
- 不新增 `/api/tasks/drum/rotate` 之类按动作拆分的端点。
- `TaskController` 根据 `TaskType` 校验必需参数。

### 决策 3：执行器复用现有手动用例

新增六个执行器：

- `RotateDrumTaskExecutor` → `RotateDrumUseCase`
- `HomeDrumTaskExecutor` → `HomeDrumUseCase`
- `MoveRobotArmTaskExecutor` → `MoveRobotArmUseCase`
- `HomeRobotArmTaskExecutor` → `HomeRobotArmUseCase`
- `ClearRobotFaultTaskExecutor` → `ClearRobotFaultUseCase`
- `ClearDriveFaultTaskExecutor` → `ClearDriveFaultUseCase`

现有六个设备动作执行器不变。所有执行器仍实现统一 `TaskExecutor`。

### 决策 4：删除 `DeviceController` 同步控制接口

- 保留 `/api/devices/register`、`/api/devices/activate`。
- 删除 `/api/devices/drum/*`、`/api/devices/robot/*`、`/api/devices/drive/clear-fault` 等控制接口。
- 查询接口继续由 `DeviceQueryController` 提供。
- 手动用例本身保留，作为执行器内部能力。
- **BREAKING**：调用同步控制接口的客户端必须改走任务接口。

### 决策 5：前端全部走任务

- 转筒旋转/归位、机械手移动/归位、清故障、盘匣/光驱/取放盘按钮全部调用 `createDeviceActionTaskApi`。
- 前端不再调用 `/api/devices/*` 控制接口。
- 动画继续由 WebSocket 事件驱动；任务失败显示错误。
- 设备注册、激活仍同步调用 `/api/devices/*`。

## Risks / Trade-offs

- **[BREAKING 控制接口]** → 同步更新前端和外部调用说明。
- **[任务接口参数变多]** → 按 TaskType 做严格校验，错误信息明确。
- **[维护动作也进入队列]** → 统一排队和锁语义；急停/维护类操作如需要旁路，后续单独设计。
- **[执行器数量增加]** → 注册表按 TaskType 自动映射，调度器不变。
- **[测试延后]** → 生产代码先编译通过，测试后续统一修正。

## Migration Plan

1. 扩展 `TaskType` 和六个 spec。
2. 扩展 `TaskFactory` 和 `CreateTaskCommand` 参数使用。
3. 新增六个执行器并复用现有手动用例。
4. 扩展 `TaskController` 校验。
5. 删除 `DeviceController` 同步控制接口。
6. 前端控制按钮改走任务 API。
7. 回滚：恢复 DeviceController 接口和前端调用；任务类型保留不影响旧逻辑。

## Open Questions

- 急停/清故障是否允许绕过任务队列？当前统一入队。
- 转筒旋转/机械手移动是否需要在任务列表中展示具体目标参数？当前通过 spec 记录，读模型仅展示 task_type。
