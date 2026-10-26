## ADDED Requirements

### Requirement: 读侧直接查询写侧 PO

系统 SHALL 让设备状态读取直接查询 `device`、`drive`、`magazine`、`disc` 等写侧 PO 表，并在应用层组装 DTO；不得依赖 `*_view` 读模型表。

#### Scenario: 设备快照

- **WHEN** 查询设备状态或推送 snapshot
- **THEN** 从 `device` PO 取转筒/机械手状态，从 `drive`/`magazine`/`disc` PO 取台账，组装 `DeviceStatusVO`

#### Scenario: 光驱台账

- **WHEN** 读取设备光驱列表
- **THEN** 查询 `drive` 表并按 `deviceId` 过滤

#### Scenario: 盘匣与槽位

- **WHEN** 读取盘匣列表
- **THEN** 查询 `magazine` 表并解析 `slots` 字段，不查询 `magazine_view`

#### Scenario: 光盘位置

- **WHEN** 读取光盘位置
- **THEN** 从 `disc` PO 的 `currentType/currentMagazineId/currentSlotIndex/currentDriveId` 组装位置

### Requirement: DTO 在应用层组装

系统 SHALL 在应用/读服务层完成 PO → VO 的映射；缺失的展示字段可以推导或留空，不得为读侧向 PO 增加冗余字段。

#### Scenario: 机械手 Z 位置

- **WHEN** 组装机械手状态
- **THEN** 从 `device` PO 的机械手目标字段推导 `zPosition`，或按现有写模型返回

#### Scenario: 不修改写 PO

- **WHEN** 需要新的展示字段
- **THEN** 优先在组装层推导；不得为查询方便修改 PO/表结构

### Requirement: 写侧 PO 唯一持久化模型

系统 SHALL 保持 `device/drive/magazine/disc/task/process_instance` 为唯一持久化模型，字段与聚合/实体对应。

#### Scenario: 建档

- **WHEN** 新设备建档
- **THEN** 只写聚合 PO，不写任何视图表

#### Scenario: 状态变更

- **WHEN** 聚合状态变化
- **THEN** 由仓储保存聚合 PO，读侧立即看到最新数据，无需投影延迟
