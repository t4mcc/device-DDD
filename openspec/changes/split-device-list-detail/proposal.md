## Why

当前 `GET /api/devices` 会为每台设备组装完整状态（drives、robots、magazines、所有槽位/光盘 ID），设备一多响应体就非常大，列表页却只需要知道有哪些设备。改为两步：先请求设备 ID/摘要列表，再按选中 ID 请求完整设备信息。

## What Changes

- `GET /api/devices` 只返回轻量设备列表：`deviceId/model/status/activated`，不包含光驱、机械手、盘匣和槽位。
- 新增 `GET /api/devices/{deviceId}` 返回完整 `DeviceStatusVO`（drives/robots/转筒结构/magazines 槽位）。
- UI 使用 **Tab 页签**展示设备：Tab 标签为设备名称，默认激活第一个 Tab；点击其他 Tab 时只请求该设备的 `deviceId` 详情并重连实时通道。
- UI 首屏/刷新：先取设备列表并渲染 Tab，再按当前激活 Tab 的设备 ID 请求详情；列表刷新时保留仍存在的激活 Tab，不存在的 Tab 关闭。
- WebSocket snapshot/event 仍负责当前选中设备的实时更新；设备列表只在增删/刷新时重取。
- `DeviceStatusQueryService` 增加 `getSummaries()`；`getAllStatuses()` 不再用于列表页。
- 添加设备成功后刷新列表并请求新设备详情；删除成功后刷新列表并请求下一台设备详情（没有则清空）。
- **BREAKING**（内部/UI）：`GET /api/devices` 响应从“完整设备状态列表”变为“设备摘要列表”。

## Capabilities

### New Capabilities

- `device-list-summary`: 设备列表只返回标识和摘要，避免大响应体。
- `device-detail-by-id`: 按设备 ID 返回完整设备结构与台账。
- `ui-two-step-device-load`: UI 先取列表、再按 ID 取详情，并处理切换/增删。

### Modified Capabilities

<!-- openspec/specs/ 当前为空，无既有主规格需要修改 -->

## Impact

- `device-job-type`：新增 `DeviceSummaryVO`。
- `device-job-infrastructure`：`DeviceStatusQueryService` 增加摘要组装；详情继续复用 `getStatus`。
- `device-job-trigger`：`DeviceController` 增加 `GET /api/devices/{deviceId}`，列表改为返回摘要。
- `device-job-ui`：设备 API 增加详情接口；`useDrumAnimation` 改为“列表 + 详情”两步加载；设备切换/增删只请求当前设备详情。
- 测试：列表不含大对象、详情完整、切换设备只请求一次详情。
