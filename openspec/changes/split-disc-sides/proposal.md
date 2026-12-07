## Why

当前 `Disc` 聚合把“物理光盘结构”和“介质写入记录”混在一起：`usedCapacity`、`status`、`disabled` 都是面向某个可写盘面的数据，却保存在整张光盘上。参考 `com.vale.hub` 的 `Disc` / `DiscSide` 处理，物理光盘只维护身份、位置、型号和朝上盘面，每个可写盘面用独立的 `DiscSide` 聚合维护容量、已用空间和生命周期。这样双面盘、单面盘和后续翻盘流程才能在不破坏聚合边界的前提下统一表达。

## What Changes

- **BREAKING**：拆分光盘模型为两个聚合：
  - `Disc`：物理光盘，维护 `discId`、`discCode`、`serialNumber`、`deviceId`、`model`、`homeLocation`、`currentLocation`、`faceUpSide`。
  - `DiscSide`：盘面，维护 `discSideId`、`discId`、`side`、`capacity`、`usableCapacity`、`usedCapacity`、`status`、`disabled`。
- 新增 `DiscSideId`、`SideType`（A/B、`flip()`）与 `DiscSideStatus`（`UNUSED`/`WRITING`/`FULL`/`CLOSED`/`ABNORMAL` 及受控状态迁移）。
- `DiscModel` 增加 `sideCount`、`capacityPerSide()`、`usableCapacityPerSide()`、`sides()`；现有型号默认单面，结构上支持双面型号。
- 从 `Disc` 删除 `usedCapacity`、`status`、`disabled`；这些字段迁移到对应 `DiscSide`。
- 型号确认与扫描发现型号时，由应用层为光盘创建缺失的盘面；单面盘只创建 A 面，双面盘创建 A/B 两面。
- 扫描结果改为按盘面表达：型号仍属于物理光盘，介质状态作用于当前朝上盘面（默认 A）。
- 刻录与逻辑盘物理选盘改为选择 `DiscSideTarget`（物理光盘 + 具体盘面）：容量、剩余空间、可写性与最终写入记账都来自 `DiscSide`。
- 新增 `disc_side` 表与 Flyway 迁移；现有 `disc.used_capacity/status/disabled` 数据回填为 A 面记录，旧列在兼容期后删除。
- 查询与界面改为按盘面展示容量和状态；`DiscStatus` 不再作为物理光盘的唯一状态来源。
- 不改变 `DiscLocation` 作为光盘位置唯一权威的规则，也不改变文件块分配与逻辑盘聚合。

## Capabilities

### New Capabilities

- `disc-side-lifecycle`: 物理光盘与盘面聚合的边界、单/双面型号、盘面容量与状态迁移、型号确认/扫描后的盘面创建、刻录选面与持久化映射。

### Modified Capabilities

<!-- openspec/specs/ 当前没有已归档的光盘规格；本变更新增盘面能力。 -->

## Impact

- `device-job-domain`：新增 `DiscSide`、`DiscSideId`、`SideType`、`DiscSideStatus`、`DiscSideTarget`、`DiscSideRepository`；重构 `Disc`、`DiscModel`、`DiscScanResult`；移除/迁移 `DiscStatus`。
- `device-job-case`：确认介质、扫描结果、刻录选盘、资源校验、逻辑盘物理容量回写改为按盘面处理；新增盘面创建编排。
- `device-job-infrastructure`：新增 `DiscSidePO`/Mapper/Service/Converter/Repository；改造 `DiscConverter`、`DiscRepositoryImpl` 的可用盘查询。
- `device-job-type`：`DiscPO` 删除盘面字段（兼容期保留），新增 `DiscSidePO`；`DiscVO` 增加盘面信息。
- `device-job-app`：新增 Flyway 迁移（`disc_side` 建表、现有光盘 A 面回填、旧列清理）。
- `device-job-ui`：光盘列表/状态展示改为按盘面读取容量与状态。
- 测试：`Disc` 物理结构、`DiscSide` 状态迁移、侧创建、选盘与容量回写、扫描按面落库、PO 往返映射。
