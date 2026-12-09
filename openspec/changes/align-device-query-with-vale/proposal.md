## Why

设备查询目前没有查询用例和端口：`DeviceController` 直接注入 `DeviceStatusQueryService`，详情返回平铺的 `DeviceVO`（`magazines[].slots` 是逗号字符串），前端还要额外 `POST /api/devices/query/discs` 才能拿到光盘。返回结构既没有物理层级，也和 `vale` 的查询契约（`QueryDeviceUseCase` + `CommonDto` + `DeviceSummaryVO` / `DeviceDetailVO`）不一致，设备页无法只按“列 → 层 → 盘匣”渲染，更不该展示独立的光盘层。

## What Changes

- 新增 `CommonDto<T>`（`data/success/msg`），查询用例统一返回 `CommonDto`，HTTP 控制器再映射为现有 `R`。
- 新增查询用例 `QueryDeviceUseCase` 与实现：
  - `listDevices()` → `CommonDto<List<DeviceSummaryVO>>`
  - `getDeviceDetail(deviceId)` → `CommonDto<DeviceDetailVO>`
  - `listMagazineSlots(magazineId)` → `CommonDto<List<DeviceSlotVO>>`
- 新增出站端口 `DeviceQueryPort` 与基础设施适配器，直接查询写侧 PO，不引入读模型表。
- 新增设备查询 VO 包，按物理层级组织：
  - `DeviceSummaryVO`：标识、名称、型号、连接状态、激活状态
  - `DeviceDetailVO`：标识、名称、型号、IP/端口、激活/连接状态、拓扑、盘匣总数与光盘总数、`columns → layers → magazines`、光驱、机械手
  - `DeviceMagazineVO`：列/层/盘匣序号、槽位数、占用数、开合状态
  - `DeviceSlotVO`：槽位号、状态、嵌套 `DeviceDiscVO`
  - `DeviceDriveVO`、`DeviceRobotVO`、`DeviceTopologyVO`
- 拆分只读 HTTP 入口：`DeviceQueryController`（`GET /api/devices`、`GET /api/devices/{deviceId}`）与 `MagazineQueryController`（`GET /api/magazines/{magazineId}/slots`）；写操作仍留在 `DeviceController`。
- **BREAKING**（内部 UI）：`GET /api/devices`、`GET /api/devices/{deviceId}` 的返回结构改为 `DeviceSummaryVO` / `DeviceDetailVO`；移除 `POST /api/devices/query/discs`。
- 设备详情不再内嵌全部槽位（当前 450 个盘匣 × 12 槽位），盘匣只返回 `slotCount/occupiedCount`，槽位在打开盘匣抽屉时按需查询。
- 设备页移除独立“光盘”分区，光盘只作为槽位内部信息出现；刻录/扫描/回迁入口移到槽位详情。
- 设备页 mapper 改为直接消费 `columns → layers → magazines`，不再在浏览器里从扁平盘匣数组分组。

## Capabilities

### New Capabilities

- `device-query-contract`: 设备列表、设备详情、盘匣槽位的查询契约：用例返回 `CommonDto`，控制器映射 `R`，详情按物理层级返回，槽位按需查询，设备页不展示独立光盘层。

### Modified Capabilities

<!-- openspec/specs/ 目前没有设备查询相关主规格；本变更新增查询契约能力。 -->

## Impact

- `device-job-type`：新增 `CommonDto` 与 `DeviceSummaryVO`、`DeviceDetailVO`、`DeviceTopologyVO`、`DeviceColumnVO`、`DeviceLayerVO`、`DeviceMagazineVO`、`DeviceSlotVO`、`DeviceDiscVO`、`DeviceDriveVO`、`DeviceRobotVO`。
- `device-job-case`：新增 `port/in/QueryDeviceUseCase`、`usecase/device/QueryDeviceUseCaseImpl`、`port/out/DeviceQueryPort`。
- `device-job-infrastructure`：新增 `DeviceQueryAdapter`；`DeviceStatusQueryService` 的详情组装逻辑迁入适配器（WebSocket 仍使用的部分保留）。
- `device-job-trigger`：新增 `DeviceQueryController`、`MagazineQueryController`；`DeviceController` 移除 `GET /api/devices`、`GET /api/devices/{deviceId}`、`POST /api/devices/query/discs`。
- `device-job-ui`：`api/interface/deviceControl.ts`、`api/modules/deviceControl.ts`、`views/device/types.ts`、`mapper.ts`、`index.vue`、`DeviceResources.vue`、`ResourceDrawer.vue`、`DeviceStats.vue`；删除未使用的 `DiscCard.vue` 与旧查询函数。
- 验证：后端 `clean compile`、接口冒烟；前端 `type:check`、变更文件 ESLint、Vite 构建、设备页手工检查。
