## Why

当前模拟器只能操作一台设备：建档时盘匣/光驱/光盘 ID 都从 1 开始，`magazine`/`magazine_view` 没有 `deviceId`，快照查询也基本不按设备过滤。直接加第二台设备会发生 ID 冲突、读到别人的盘匣。需要先把资源按设备隔离，再提供“添加设备/删除设备”按钮和接口。

## What Changes

- 新增设备生命周期接口：
  - `GET /api/devices`：**唯一的设备读取接口**。每台设备一次返回光驱列表、机械手、转筒结构（列/层/盘匣/槽位/当前列/状态）以及盘匣槽位与光盘 ID。
  - `POST /api/devices`：添加设备（读 PLC 型号 → 建档 → 返回设备列表项；设备 ID 由应用层生成，前端不传）。
  - `DELETE /api/devices/{deviceId}`：删除设备及设备级资源；有运行中/待执行任务或设备锁时拒绝。
- 设备读取不再分散到 `/api/devices/query/status|drum|drives|robots|magazines|discs`；UI 只使用设备列表接口 + WebSocket 推送。
- 目标设备几何固定为 **6 列 × 12 层 × 5 盘匣/层 × 12 盘/盘匣**（360 盘匣 / 4320 光盘位）；设备列表直接返回该结构。
- 资源按设备隔离：
  - `Magazine` 聚合、`magazine` 表、`magazine_view` 增加 `deviceId`；盘匣/光盘/光驱 ID 改用 `IdGenerator` 全局唯一分配。
  - `MagazineRepository.findByCoordinate`、`DiscRepository.findByPosition` 增加设备维度。
  - `DeviceStatusQueryService` 的盘匣/机械手/光驱查询按 `deviceId` 过滤。
- 设备快照/任务/调度继续以 `deviceId` 为单位；删除设备时清理设备、光驱、盘匣、光盘及只读台账视图。
- UI 增加设备列表/选择、`添加设备`、`删除设备`：添加后自动切到新设备并重连实时通道；删除后清空场景并断开该设备订阅。
- 删除只做资源清理，不删除历史任务记录（保留审计）；新增设备必须使用未占用 ID。
- **BREAKING**：`magazine`/`magazine_view` 表增加 `device_id` 列并回填现有设备 1；新建设备的资源 ID 不再是 1 基连续值。

## Capabilities

### New Capabilities

- `device-lifecycle`: 设备列表、添加、删除及其安全校验。
- `device-scoped-resources`: 每台设备独立拥有盘匣/光盘/光驱，ID 全局唯一、查询按设备隔离。
- `ui-device-management`: UI 设备列表/选择、添加/删除按钮与实时通道切换。

### Modified Capabilities

<!-- openspec/specs/ 当前为空，无既有主规格需要修改 -->

## Impact

- `device-job-domain`：`Magazine` 增加 `deviceId`；仓储坐标查询增加设备维度。
- `device-job-type`：`MagazinePO`/`MagazineViewPO` 增加 `deviceId`；新增设备列表 VO、创建/删除请求。
- `device-job-infrastructure`：`DeviceProvisionAdapter` 按设备建档并分配唯一 ID；新增设备删除适配器；转换器、查询服务按设备过滤。
- 型号配置：新增/调整 6×12×5×12 的型号几何（PLC 型号码待现场确认）；已有 15 层设备需要迁移或重新建档。
- `device-job-case`：新增 `CreateDeviceUseCase`、`DeleteDeviceUseCase`、`ListDevicesUseCase`；删除前校验活动任务与锁。
- `device-job-trigger`：`DeviceController` 增加列表/创建/删除端点。
- `device-job-ui`：设备 API、`index.vue` 设备管理区、`useDrumAnimation` 动态 `deviceId`、WebSocket 重连/清理。
- 数据库：`magazine`、`magazine_view` 增加 `device_id` 并回填 `1`；现有设备 1 数据不变。
- 测试：双设备建档 ID 不冲突、快照按设备隔离、删除清理与忙碌拒绝、UI 类型检查。
