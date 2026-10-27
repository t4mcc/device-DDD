## Context

多设备改造后，`GET /api/devices` 直接返回 `List<DeviceStatusVO>`，每台设备都包含 drives/robots/magazines 及全部槽位。设备数量增加时列表响应体会非常大，但列表页实际只需要设备 ID 和少量摘要字段。

## Goals / Non-Goals

**Goals:**

- 列表接口轻量：只查 `device` 表并返回摘要。
- 详情接口按 ID 返回完整设备结构。
- UI 首屏/刷新/切换/增删都遵循“先列表、后详情”。
- 不改变 WebSocket 实时更新机制。

**Non-Goals:**

- 不引入缓存层或分页（当前设备数量有限）。
- 不改变读侧“直接查写侧 PO”方案。
- 不改变设备创建/删除/调度逻辑。

## Decisions

### 1. 两个读取接口

- `GET /api/devices` → `List<DeviceSummaryVO>`
  - 字段：`deviceId, deviceName, model, status, activated`
  - `deviceName` 优先取 `device.device_name`；为空时回退 `model`，再回退 `设备-{deviceId}`。名称直接存写侧 PO，不进入 `Device` 聚合。
  - 只查 `device` 表，不查 drive/magazine/disc/process。
- `GET /api/devices/{deviceId}` → `DeviceStatusVO`
  - 复用 `DeviceStatusQueryService.getStatus(deviceId)`，包含 drives/robots/magazines 与布局。

`DeviceStatusVO` 结构不变，作为详情 DTO；列表使用新增的轻量 `DeviceSummaryVO`。

### 2. 服务层

- `DeviceStatusQueryService.getSummaries()`：`deviceService.list()` → `DeviceSummaryVO`。
- `getStatus(deviceId)` 保持现有 PO 组装逻辑（见 `read-from-write-pos`）。
- 删除/保留 `getAllStatuses()` 均可：不再被列表接口使用，若无人调用可删除。

### 3. 控制器

- `DeviceController.list()` 改为返回摘要列表。
- 新增 `@GetMapping("/{deviceId}")` 返回详情；与 `@DeleteMapping("/{deviceId}")` 按 HTTP 方法区分。
- 设备不存在时返回 `R.ok(null)` 或 `R.fail("设备不存在")`；UI 按 null/失败处理。

### 4. UI 两步加载

新增 API：

```ts
queryDevicesApi(): Promise<DeviceSummary[]>
queryDeviceDetailApi(deviceId): Promise<DeviceStatus>
```

`useDrumAnimation`：

- `refresh()`：先取摘要列表并渲染设备 Tab；默认激活第一个 Tab，如果当前激活设备仍在列表中则保留。确定激活 `deviceId` 后再请求该设备详情并 `applySnapshot`。
- 点击其他 Tab：切换激活 `deviceId`，只请求该设备详情，并重连 WebSocket；不会请求其他设备详情。
- `watch(deviceId)` 在 index.vue 中负责重连 WebSocket；详情请求由 `refresh`/切换逻辑触发。
- `createDevice`：调用创建接口 → 刷新摘要列表 → 请求新设备详情。
- `deleteDevice`：调用删除接口 → 刷新摘要列表 → 请求剩余设备详情，或清空。
- WebSocket snapshot 仍可直接 `applySnapshot`，用于实时更新，不触发列表请求。

### 5. 错误与竞态

- 列表请求失败：显示错误，保留已有设备选择；可再次刷新。
- 详情请求失败：保留当前 deviceId，显示错误，不切换到其他设备。
- 快速切换设备时，用请求序号/当前 `deviceId` 校验丢弃过期详情响应，避免旧设备详情覆盖新设备。
- 设备删除后详情返回 null → 清空场景并刷新列表。

## Risks / Trade-offs

- 切换设备多一次请求 → 换取列表轻量，可接受。
- 列表与详情可能短暂不一致 → WebSocket snapshot 会校准。
- 当前设备被删除后列表与详情并发 → 以最新列表为准，详情失败时清空。
- `GET /api/devices` 响应结构变化 → 仅内置 UI 使用；对外若有调用方需同步。

## Migration Plan

1. 后端发布摘要列表 + 详情接口。
2. 前端改为两步加载。
3. 无数据库迁移；回滚前端即可恢复旧列表使用方式（后端详情接口可保留）。

## Open Questions

- 列表摘要是否需要 `ip/port`（当前仅 id/model/status/activated）。
- 是否需要列表分页；当前设备数量下不需要。
