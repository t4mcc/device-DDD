## Context

当前设备查询链路：

- `DeviceController` 直接依赖基础设施 `DeviceStatusQueryService`，没有查询用例与端口。
- 列表返回 `DeviceSummaryVO`，详情返回平铺 `DeviceVO`：`magazines[].slots` 是以逗号拼接的 `slot:discId` 字符串，前端再解析。
- 前端设备页还要额外调用 `POST /api/devices/query/discs` 取光盘，形成第二个请求。
- 前端在浏览器里把扁平盘匣数组按 `columnNo/layerNo` 分组，盘匣序号靠前端排序推断。
- `vale` 的查询契约是：`QueryDeviceUseCase` 返回 `CommonDto`，控制器映射为 `R`；详情按“抽屉 → 盘匣 → 抽片 → 光盘”组织，盘匣槽位按需查询。

设备页的展示范围已经明确：设备页签 → 概览 → 统计 → 盘匣导航（列 → 层 → 盘匣）→ 光驱 → 机械手；**不展示独立的光盘层**。光盘只作为槽位内部信息出现。

## Goals / Non-Goals

**Goals:**

- 设备查询走用例端口，返回 `CommonDto`，控制器只做 `R` 映射。
- 列表与详情拆分清晰：列表只要摘要，详情返回物理层级与部件。
- 详情按 `columns → layers → magazines` 组织，盘匣自带 `magazineIndex`，前端不再自行分组和编号。
- 槽位按需查询：打开盘匣抽屉时请求 `GET /api/magazines/{magazineId}/slots`，槽位内嵌光盘。
- 设备页移除独立光盘分区与相关查询，光盘只在槽位详情出现。
- 详情响应不再包含全部槽位，降低响应体。

**Non-Goals:**

- 不引入读模型表、缓存层或分页；仍直接查询写侧 PO。
- 不改变设备创建、删除、激活、任务下发与 WebSocket 推送。
- 不照搬 vale 的 `drawers`、`flippers`、`deviceCode`：device-job 没有抽屉、翻盘器和设备编码。
- 不保留 `POST /api/devices/query/{status,drum,drives,robots,magazines,discs}` 这套平铺查询（前端已不再使用）。

## Decisions

### 1. 统一结果对象 `CommonDto`

在 `device-job-type` 新增：

```java
public record CommonDto<T>(T data, boolean success, String msg) {
    static <T> CommonDto<T> ok(T data, String msg);
    static <T> CommonDto<T> fail(String msg);
}
```

- 用例层返回 `CommonDto`，表达“业务成功/失败 + 提示”。
- 控制器映射：`result.success() ? R.ok(result.data()) : R.fail(result.msg())`，HTTP 契约仍是 `R`，前端请求层不用改。
- 不复用 `R`：`R` 是 HTTP 层结构，用例层不应依赖它（与 vale 的分层一致）。

### 2. 查询用例与端口

`device-job-case`：

```java
public interface QueryDeviceUseCase {
    CommonDto<List<DeviceSummaryVO>> listDevices();
    CommonDto<DeviceDetailVO> getDeviceDetail(long deviceId);
    CommonDto<List<DeviceSlotVO>> listMagazineSlots(String magazineId);
}
```

`device-job-case/port/out/DeviceQueryPort`：

```java
List<DeviceSummaryVO> listDevices();
Optional<DeviceDetailVO> getDeviceDetail(DeviceId deviceId);
Optional<List<DeviceSlotVO>> listMagazineSlots(long magazineId);
```

`QueryDeviceUseCaseImpl` 负责参数校验与 `CommonDto` 包装；设备/盘匣不存在时返回可读失败提示，不抛异常。

基础设施 `DeviceQueryAdapter` 实现端口，直接查询 `DeviceService`、`MagazineService`、`DiscService`、`DriveService`、`DiscSideService`。现有 `DeviceStatusQueryService` 的组装逻辑迁入适配器；WebSocket 仍在用的方法保留，删除仅供控制器使用的 `getStatus/getSummaries`。

### 3. 设备查询 VO 形状

`device-job-type` 新增 `org.dxy.type.vo.device` 包：

```java
record DeviceSummaryVO(long deviceId, String deviceName, String deviceModel, String status, boolean active)

record DeviceDetailVO(long deviceId, String deviceName, String deviceModel, String deviceIp, Integer devicePort,
                      boolean active, String status, DeviceTopologyVO topology, String drumStatus, int currentColumn,
                      int magazineCount, int discCount, List<DeviceColumnVO> columns,
                      List<DeviceDriveVO> drives, DeviceRobotVO robot)

record DeviceTopologyVO(int columns, int layers, int magazinesPerLayer, int slotsPerMagazine)

record DeviceColumnVO(int columnIndex, List<DeviceLayerVO> layers)

record DeviceLayerVO(int layerIndex, List<DeviceMagazineVO> magazines)

record DeviceMagazineVO(long magazineId, int columnIndex, int layerIndex, int magazineIndex,
                        int globalMagazineIndex, int slotCount, int occupiedCount, String openState)

record DeviceSlotVO(int position, String state, DeviceDiscVO disc)

record DeviceDiscVO(long discId, String discCode, String model, String faceUpSide, List<DiscSideVO> sides)

record DeviceDriveVO(long driveId, String status, String trayState, boolean trayOpen, Long currentDiscId)

record DeviceRobotVO(String status, Long carryingDiscId)
```

- 与 vale 的差异：`columns/layers` 替代 `drawers`；`robot` 单对象替代 `arms`；无 `flippers`；无 `deviceCode`；增加 `drumStatus/currentColumn` 以支撑概览。
- ID 统一 `long`，由 `JacksonConfig` 的 `ToStringSerializer` 序列化为字符串；前端类型按 `string` 声明，进入页面模型时转 `number`。
- `DeviceMagazineVO` 同时给 `magazineIndex`（层内序号）和 `globalMagazineIndex`（全局序号），前端直接使用，不再推算。

### 4. 详情只给盘匣统计，槽位按需查询

- 详情中每个盘匣只返回 `slotCount / occupiedCount / openState`。
- 当前设备 450 个盘匣 × 12 槽位：详情从 5400 个槽位对象降为 450 个盘匣对象。
- 双击盘匣打开槽位弹窗时调用 `GET /api/magazines/{magazineId}/slots`，返回 12 个槽位及嵌套光盘。
- 槽位排序按 `position` 升序；空槽位 `disc` 为 `null`，`state` 为 `EMPTY`；有盘为 `OCCUPIED`。
- 槽位来源仍是 `DiscPO.currentType = IN_MAGAZINE_SLOT` 的当前位置投影，不新增槽位表。

### 5. 设备页不展示独立光盘层

- 移除 `DeviceResources` 的“光盘”分区、`DiscCard.vue`、`DeviceStats` 的光盘卡，以及 `queryDiscsApi` 调用。
- 光盘信息只在盘匣槽位弹窗里展示（编码、型号、盘面）。
- 刻录/扫描/回迁入口从原来的光盘卡片移到槽位详情：选中槽位内光盘后才显示动作按钮。
- 详情仍保留 `discCount` 字段供其他调用方使用，设备页不渲染。

### 6. HTTP 入口拆分

- `DeviceQueryController`（`/api/devices`，只读）：
  - `GET /api/devices` → `R<List<DeviceSummaryVO>>`
  - `GET /api/devices/{deviceId}` → `R<DeviceDetailVO>`
- `MagazineQueryController`（`/api/magazines`，只读）：
  - `GET /api/magazines/{magazineId}/slots` → `R<List<DeviceSlotVO>>`
- `DeviceSnapshotController`（`/api/devices`，只读兼容）：
  - `GET /api/devices/{deviceId}/snapshot` → `R<DeviceVO>`，返回与 WebSocket snapshot 一致的平铺结构
  - 仅供 3D 转筒页：转筒页需要全部槽位占用，若改用层级详情需对 450 个盘匣逐个请求槽位
- `DeviceController` 保留创建、删除、激活、批量确认介质；删除三个查询映射。
- 前端 `api/modules/deviceControl.ts` 删除不会再命中的旧查询函数。

## Risks / Trade-offs

- **[槽位多一次请求]** 打开盘匣槽位弹窗才请求 12 个槽位 → 首次打开有轻微延迟，可接受；详情响应显著变小。
- **[按需查询失败]** 盘匣不存在或标识非法 → 用例返回失败提示，弹窗展示空态并提示重试。
- **[接口结构变更]** 列表/详情 JSON 字段全部变化 → 仅内部 UI 使用；前后端需同一版本发布。
- **[光盘入口变化]** 不再有独立光盘列表 → 刻录/扫描/回迁必须经槽位进入；任务管理页仍可看到任务。
- **[3D 转筒页兼容]** 转筒页需要全部槽位占用 → 保留只读快照接口，避免层级详情内嵌 5400 个槽位或前端逐个查询。
- **[vo 包膨胀]** 新增多个小 record → 都是查询契约的显式字段，避免前端再解析字符串。
- **[设备编码缺失]** 不提供 `deviceCode` → 与 vale 字段对齐程度降低，但避免伪造不存在的业务字段。

## Migration Plan

1. 新增 `CommonDto`、查询 VO、`QueryDeviceUseCase`、`DeviceQueryPort`、`DeviceQueryAdapter`。
2. 新增 `DeviceQueryController`、`MagazineQueryController`，前端切到新接口。
3. 前端 mapper/页面改为列 → 层 → 盘匣 + 槽位懒加载，移除光盘分区。
4. 删除 `DeviceController` 旧查询映射与前端旧查询函数、`DiscCard.vue`。
5. 后端 `clean compile`，前端 `type:check`、ESLint、构建、设备页手工检查。
6. 回滚：恢复旧 `DeviceVO` 详情与 `POST /query/discs`；前端恢复扁平盘匣与光盘分区。

## Open Questions

- 槽位内光盘的刻录/扫描/回迁是否需要显示盘面容量？当前只展示编码、型号、朝上面。
- 盘匣抽屉是否需要记住上次打开的盘匣？当前每次打开重新请求槽位。
