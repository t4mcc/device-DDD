## Why

设备动作已经统一为任务，但 `DeviceController` 仍保留同步控制接口，和 `TaskController` 的设备动作任务重复。结果是同一操作存在同步/异步两套入口、两套错误处理和两条前端调用路径；设备激活反而成为少数同步接口之一。

设备控制应统一为创建任务；只有设备注册、激活和查询保持同步。

## What Changes

- 删除 `DeviceController` 中所有设备控制接口，只保留注册、激活；查询继续由 `DeviceQueryController` 提供。
- 为尚未任务化的设备动作新增 `TaskType`：
  - `ROTATE_DRUM`
  - `HOME_DRUM`
  - `MOVE_ROBOT_ARM`
  - `HOME_ROBOT_ARM`
  - `CLEAR_ROBOT_FAULT`
  - `CLEAR_DRIVE_FAULT`
- 为这些任务新增对应 spec、`TaskFactory` 创建方法、`TaskExecutor`。
- 执行器复用现有同步手动用例，硬件执行和聚合更新逻辑不复制。
- `POST /api/tasks/device-action` 扩展参数：目标列、层、槽位、光驱。
- 前端所有设备控制按钮改为创建任务，动画继续由 WebSocket 事件驱动。
- **BREAKING** 删除 `/api/devices/*` 下的同步控制接口；保留 `/api/devices/register`、`/api/devices/activate` 和查询接口。
- HTTP 任务接口路径和响应结构保持统一，不新增按动作拆分的端点。

## Capabilities

### New Capabilities

- `unified-device-control-tasks`: 设备控制动作统一通过任务创建和异步执行，只有注册/激活/查询保持同步。

### Modified Capabilities

<!-- openspec/specs/ 当前为空，无既有主规格需要修改。 -->

## Impact

- `device-job-type`：扩展 `TaskType`、`DeviceActionTaskRequest`。
- `device-job-domain`：新增六个 spec、扩展 `TaskFactory`。
- `device-job-case`：新增六个执行器，复用现有手动用例；创建用例扩展任务类型映射。
- `device-job-trigger`：删除 `DeviceController` 控制接口，扩展任务请求校验。
- `device-job-ui`：设备控制按钮全部改走任务 API。
- `device-job-app`：无数据库变更。
- 测试：按当前约定暂不修改测试，后续再补统一控制入口测试。
