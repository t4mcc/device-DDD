## ADDED Requirements

### Requirement: 资源归属设备

系统 SHALL 让盘匣、光盘、光驱资源都归属于明确的 `deviceId`；`magazine`/`magazine_view` 必须持久化 `deviceId`。

#### Scenario: 盘匣建档

- **WHEN** 为设备 A 建档盘匣
- **THEN** 盘匣行与台账行都记录设备 A 的 `deviceId`

#### Scenario: 光盘归属

- **WHEN** 光盘写入台账
- **THEN** `disc_location_view.deviceId` 与所属设备一致

### Requirement: 资源 ID 全局唯一

系统 SHALL 为新建的盘匣、光盘、光驱分配全局唯一 ID，不得从 1 重新开始或与已有设备冲突。

#### Scenario: 添加第二台设备

- **WHEN** 设备 1 已存在并添加设备 2
- **THEN** 设备 2 的盘匣/光盘/光驱 ID 与设备 1 不重叠

#### Scenario: 同型号两台设备

- **WHEN** 两台设备使用相同型号
- **THEN** 各自拥有独立的盘匣/光盘/光驱资源，互不覆盖

### Requirement: 查询按设备隔离

系统 SHALL 让设备快照、盘匣/机械手/光驱查询与坐标解析都按 `deviceId` 过滤；一台设备的资源不得出现在另一台设备的快照中。

#### Scenario: 查询设备 A 快照

- **WHEN** 请求设备 A 的 `DeviceStatus`
- **THEN** 只返回设备 A 的 drives、robots、magazines

#### Scenario: 坐标解析

- **WHEN** 按列/层/盘匣/盘位查找资源
- **THEN** 必须在指定设备范围内查找

### Requirement: 目标型号几何

系统 SHALL 按目标型号 6 列 × 12 层 × 5 盘匣/层 × 12 盘/盘匣建档（360 盘匣、4320 光盘位），设备列表返回的转筒结构必须与该配置一致。

#### Scenario: 新设备建档

- **WHEN** 添加目标型号设备
- **THEN** 盘匣数为 360、光盘数为 4320，转筒层数为 12

#### Scenario: UI 控件数量

- **WHEN** UI 使用设备列表渲染控件
- **THEN** 列/层/盘匣/盘位控件数量与 6×12×5×12 一致

### Requirement: 现有设备不受影响

系统 SHALL 在增加 `deviceId` 列时回填现有设备数据，保持设备 1 的现有盘匣/光盘/光驱可继续使用。

#### Scenario: 升级现有数据库

- **WHEN** 执行迁移后查询设备 1
- **THEN** 原有盘匣、光盘、光驱和快照保持可用
