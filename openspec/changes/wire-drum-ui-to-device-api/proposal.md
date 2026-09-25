## Why

`three-drum` 3D 模拟器目前是**纯前端自嗨**：点击「旋转/抓取/交盘/刻录」只在 Three.js 里做动画，完全不调用后端。后端已经有完整的设备控制 HTTP 接口（`DeviceController` 手动机构控制、`TaskController` 任务命令），但页面没接上，导致演示时「看到的动作」和「系统真实状态」是两套。需要把页面与后端设备控制**适配起来**：页面动作 = 真下发命令，页面状态 = 真读后端状态。

## What Changes

- 前端新增设备控制 API 封装（`device-job-ui/src/api/modules/deviceControl.ts`），统一对接：
  - 设备手动机构控制：`/api/devices/drum/rotate`、`/drum/home`、`/magazine/open`、`/magazine/close`、`/drive/tray/eject`、`/drive/tray/retract`、`/robot/home`、`/robot/clear-fault`、`/drive/clear-fault`
  - 任务命令：`/api/tasks/burn|scan|migrate|move|cancel|disc/recover|alarm/ack`
- 3D 页面 `three-drum` 的控制按钮由「本地动画」改为「调后端命令 + 依据返回/查询结果驱动动画」：
  - 选列 → `RotateDrum`；选层 → 机械手 Z（本地展示，或读后端）
  - 抓取/交盘/还盘/刻录 → 创建对应任务（`burn/move`）或设备动作
  - 重置/维护 → `drum/home`、`robot/home`、`magazine/open|close`、`drive/tray/eject|retract`、`clear-fault`
- 新增**设备状态查询接口**（后端）：`GET /api/devices/{id}/status`、`GET /api/devices/{id}/drum`、`GET /api/devices/{id}/drives`、`GET /api/devices/{id}/robots`、`GET /api/devices/{id}/magazines`（基于已有读模型视图），供页面轮询/刷新真实状态。
- 页面状态显示（滚筒对位列、机械手状态/Z、光盘位置、光驱状态、刻录状态）改为来自后端查询/事件结果，而非本地枚举。
- **BREAKING**（前端内部）：`useDrumAnimation` 的状态不再作为唯一真相；改为「命令 + 刷新」驱动。
- 约定沿用：所有写接口 `@RequestBody` + request DTO 在 `device-job-type`；查询接口返回读模型 VO/DTO。

## Capabilities

### New Capabilities
- `device-control-api`: 后端设备机构控制与任务命令的 HTTP 契约（已在 `DeviceController`/`TaskController` 实现），以及本变更新增的设备状态查询接口；是页面依赖的稳定接口契约。
- `drum-simulator-ui`: `three-drum` 3D 模拟器页面的行为——通过 `device-control-api` 下发命令、读取状态并驱动 3D 动画，页面状态与后端保持一致。

### Modified Capabilities
<!-- 无：openspec/specs 目前为空，不存在需要修改的既有 spec -->

## Impact

- **前端**：`device-job-ui/src/views/device/three-drum/`（`index.vue`、`useDrumAnimation.ts`、`useDrumModel.ts`）；新增 `src/api/modules/deviceControl.ts`；`src/api/interface` 增加请求/响应类型。
- **后端 trigger**：`DeviceController`、`TaskController`（已存在）；新增 `DeviceQueryController`（或并入 `DeviceController`）提供状态查询。
- **后端 case**：新增查询用例/端口（读 `DeviceRepository`/读模型视图，如 `drum_view`、`device_position_view`、`robot_arm_view`、`magazine_view`、`disc_location_view`、`task_status_view`）。
- **后端公共**：`device-job-type` 新增查询响应 DTO/VO。
- **接口/依赖**：前端通过 `axios`（项目已有）走 `/api/**`；无需新增第三方依赖。
- **数据**：依赖已存在的 Flyway 表与读模型投影监听器；无需新增表（除非查询需要补字段）。
- **不涉及**：领域模型聚合/命令/事件的语义不变（本次只接接口与查询）。
