## Why

当前滚筒模拟器页面复制了一套设备/任务规则（`canRotate`、`canPick`、`canBurn` 等）、大量 `:disabled` 和静默 `return`，并用 4 秒本地定时器模拟刻录。前端状态与后端真实状态容易分叉，用户也无法在任意时刻点击按钮；同一套规则需要在前后端维护两遍。

## What Changes

- **UI 只做展示与命令透传**：移除 `index.vue` 中所有按钮/输入框的 `:disabled`，移除 `useDrumAnimation.ts` 的 `canRotate/canMoveArm/canPick/canDeliver/canMoveDisc/canBurn/canReturn`，以及所有基于本地状态的前置校验和静默返回。
- 任意按钮点击都向后台发送命令；命令是否合法、资源是否存在、是否需要排队全部由后台判断，UI 只展示后台返回的错误。
- 移除前端刻录动画定时器；刻录、机械手、盘匣、光驱状态全部由后台快照与 WebSocket 事件驱动。
- 任务请求改为“用户意图 + 位置”：开合盘匣支持 `column/layer/slot`；取盘/移盘/刻录支持源位置；放盘按按钮语义携带 `targetType`，UI 不再自行计算 `magazineId`/`discId`。
- 后台为每个命令返回结构化结果（成功/失败/排队），并继续通过 WebSocket 推送权威状态。
- **BREAKING** 任务请求 DTO 增加位置字段，`discId`/`magazineId` 不再是 UI 必填项（旧字段保留兼容）。

## Capabilities

### New Capabilities

- `taskless-ui-control`: UI 无任务规则、控件永不禁用、命令透传与纯展示约束。
- `backend-command-authority`: 后端解析位置意图、校验并串行执行命令，发布权威设备与刻录状态。

### Modified Capabilities

<!-- openspec/specs/ 当前为空，无既有主规格需要修改 -->

## Impact

- `device-job-ui`：`three-drum/index.vue`、`useDrumAnimation.ts`、`api/modules/taskControl.ts`、`api/interface/deviceControl.ts`。
- `device-job-type`：任务请求 DTO（位置字段）、`DeviceStatusVO`/`DriveStatusVO`（刻录状态）。
- `device-job-trigger`：`TaskController` 将位置意图映射为命令。
- `device-job-case`：`CreateTaskUseCaseImpl` 位置解析与校验、刻录状态发布。
- `device-job-infrastructure`：`DeviceEventMapper`/`DeviceEventStreamPublisher` 增加刻录事件映射。
- 测试：补充 UI 透传、后台无效命令与排队行为的验证。
