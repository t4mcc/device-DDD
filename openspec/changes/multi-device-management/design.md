## Context

当前数据模型是“单设备 + 全局 ID”：

- `magazine`/`magazine_view` 没有 `deviceId`；
- 建档时盘匣/光盘 ID 从 1 开始连续分配，光驱 ID 为 `1..N`；
- `DeviceProvisionAdapter` 通过 `magazineService.count() == 0` 判断是否首次建档，第二次建档不会播种资源；
- `DeviceStatusQueryService.getMagazines/getRobots` 不按 `deviceId` 过滤。

直接增加第二台设备会出现 ID 冲突、快照串设备。本变更先把资源按设备隔离，再提供设备列表、添加、删除。

## Goals / Non-Goals

**Goals:**

- 支持同时存在多台设备，各自拥有独立盘匣/光盘/光驱。
- UI 能列出/切换设备，并提供“添加设备”“删除设备”按钮。
- 删除设备安全、事务化，不误删另一台设备的数据。
- 保持设备 1 的现有数据与任务流程兼容。

**Non-Goals:**

- 不改变任务调度、状态机、PLC 协议。
- 不实现跨设备任务迁移或资源池。
- 不删除历史任务记录（审计保留）。
- 不做分布式 ID 服务；继续使用 `IdGenerator` 的单机单调序列。

## Decisions

### 1. 设备生命周期 API

- `GET /api/devices`：**唯一读取接口**，返回 `List<DeviceStatusVO>`。每项包含：
  - 设备摘要：`deviceId/model/status/activated/ip/port`
  - 转筒：`drumStatus/currentColumn/layout`（列/层/盘匣/槽位）
  - `drives[]`、`robots[]`、`magazines[]`（`slots` 中带光盘 ID）
  - 目标型号布局直接为 6×12×5×12。
- `POST /api/devices`：`CreateDeviceUseCase`，与注册共用 PLC 型号读取与建档；设备已存在直接失败，返回创建后的列表项。
- `DELETE /api/devices/{deviceId}`：`DeleteDeviceUseCase`，调用领域端口 `DeviceLifecyclePort.delete(deviceId)`。
- `/api/devices/query/status|drum|drives|robots|magazines|discs` 不再由设备页使用；保留为内部/兼容接口，后续可删除。

删除前校验：
- `TaskRepository` 无该设备的 `RUNNING`/`PENDING` 任务；
- `Device.lockOwnerTaskId == null`。

### 2. 资源按设备隔离

- `Magazine` 增加 `DeviceId deviceId`；`MagazinePO`/`MagazineViewPO` 增加 `deviceId`。
- `MagazineRepository.findByCoordinate(DeviceId, column, layer, slot)`；`DiscRepository.findByPosition(DeviceId, column, layer, slot, discIndex)`。
- `DeviceStatusQueryService.getMagazines/getRobots` 按 `deviceId` 过滤；`getDrives` 已过滤。
- 需要更新建档、Burn/Scan/Migrate 动作、Pick/Recover 用例、测试等所有坐标查询调用点。

### 3. 全局唯一资源 ID

- `DeviceProvisionAdapter` 不再用 `magazineService.count() == 0` 判断首次建档，改为按目标设备判断是否已播种。
- 盘匣/光盘/光驱 ID 统一用 `IdGenerator.generateId()` 分配，保证多设备不重叠；现有设备 1 的历史 ID 保持不变。
- 新设备的 ID 不再是 1 基连续值，UI 必须使用快照里的 `driveId`/`magazineId`/`discId`，不能再用 `selectedIndex + 1` 推断。

### 4. 添加设备

- `POST /api/devices` 请求只包含 `ip/port`；设备 ID 由应用层 `IdGenerator` 生成，前端不传 ID。
- 重新注册已有设备使用 `POST /api/devices/{deviceId}/register`，ID 来自当前选中的设备，不由表单输入。
- PLC 型号读取失败 → 失败，无部分数据（建档在事务内）。
- 设备名称直接写 `device.device_name`，不进入 `Device` 聚合；添加/重新注册时按请求更新。
- 成功后返回 `DeviceStatusVO`，UI 刷新列表并选中新设备。

### 5. 删除设备

新增领域端口 `DeviceLifecyclePort`，基础设施适配器在同一事务内删除：

- `device`、`drive`、`magazine`、`disc`
- `robot_arm_view`、`device_position_view`、`magazine_view`、`disc_location_view`

保留 `task`/`task_status_view` 历史记录。删除成功后发布设备删除事件（或由控制器直接返回），UI 断开该设备订阅并清空场景。

### 6. UI 设备管理

- `index.vue` 增加设备下拉/列表与“添加设备”“删除设备”按钮；按钮无 `disabled`，由后端校验。
- `useDrumAnimation.ts` 移除硬编码 `DEVICE_ID = 1`，改为接收 `deviceId` 引用；所有任务/查询使用当前设备。
- 切换设备时：
  - `DeviceStreamClient.connect(newId)` 重连并重订阅；
  - 清空动画队列与旧 ID 查表；
  - 按新快照重建布局与 `magazineIds`/`slotDiscIds`/`driveIds`。
- 添加成功 → 刷新列表并切到新设备；删除成功 → 关闭通道、清空模型、回到未注册状态。
- 光驱相关请求使用快照 `drives[].driveId`，不再用 `selectedDrive + 1`。

### 7. 数据库迁移

```sql
ALTER TABLE magazine ADD COLUMN device_id BIGINT NULL;
ALTER TABLE magazine_view ADD COLUMN device_id BIGINT NULL;
UPDATE magazine SET device_id = 1 WHERE device_id IS NULL;
UPDATE magazine_view SET device_id = 1 WHERE device_id IS NULL;
```

新设备建档后写入真实 `deviceId`；设备 1 的数据不变。

### 8. 目标几何：6 列 × 12 层 × 5 盘匣 × 12 盘

新增型号配置（建议 `CDL-600-12`，PLC 型号码待现场确认）：`columns=6, layers=12, magazinesPerLayer=5, slotsPerMagazine=12`，即 360 个盘匣、4320 个光盘位。

- `DeviceProvisionAdapter` 按该型号播种，设备列表返回的 `layout`/`magazines` 必须与之一致。
- UI 的 `DRUM` 常量继续由 `layout` 覆盖，不能写死 15 层；切换设备时按列表项重建。
- 现有 15 层设备（CDL-600）不自动改写；如需切换，删除后按新型号重新添加，或单独做数据迁移。

## Risks / Trade-offs

- `IdGenerator` 是单进程单调序列，多实例部署需要改为分布式 ID → 当前部署单实例，保持现状并记录限制。
- 删除保留任务历史，历史记录可能引用已删除设备 → 只做审计展示，不参与资源解析。
- 旧 UI 若假设光驱 ID = 序号会错 → 本次同步改为快照 `driveId`。
- 坐标查询签名变更影响面大 → 按编译错误逐个更新，并补双设备隔离测试。
- 删除与任务并发 → 删除前校验 + 事务；任务开始与删除之间仍有竞态，可后续加设备级互斥锁。

## Migration Plan

1. 执行 `magazine`/`magazine_view` 的 `device_id` 迁移并回填 1。
2. 后端发布：设备列表/创建/删除、按设备建档与查询、全局唯一资源 ID。
3. 前端发布：设备列表/选择、添加/删除、动态 `deviceId`、按快照 `driveId` 请求。
4. 回滚前端不影响后端；回滚后端需保留新增列（向后兼容）。

## Open Questions

- 删除设备是否也需要清理历史任务（当前决定保留）。
- 设备 ID 是否允许 UI 手工指定（当前允许，冲突时失败）。
