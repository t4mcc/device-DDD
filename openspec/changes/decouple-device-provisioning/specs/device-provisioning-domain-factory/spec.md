## ADDED Requirements

### Requirement: 领域工厂决定资源结构

系统 SHALL 由领域工厂根据 `DeviceModel` 创建 `DeviceProvisioningPlan`，其中包含 Device、Drive、Magazine、Disc 集合及设备名称。

#### Scenario: 标准型号

- **WHEN** 工厂接收 6×12×5×12 型号
- **THEN** plan 包含 1 台 Device、4 个 Drive、360 个 Magazine、4320 个 Disc

#### Scenario: 槽位与 home

- **WHEN** 工厂创建 Magazine/Disc
- **THEN** 每个 Magazine 槽位指向对应 Disc，Disc 的 homeLocation 指向原盘匣槽位

#### Scenario: 小/大型号

- **WHEN** 工厂接收其他型号
- **THEN** 数量与槽位按该型号配置生成

### Requirement: 工厂不访问数据库

系统 SHALL 让 `DeviceProvisioningFactory` 只生成领域对象，不依赖 Repository、Mapper 或 DAO。

#### Scenario: 工厂依赖

- **WHEN** 检查工厂构造函数
- **THEN** 只依赖型号、ID 生成端口等领域能力，不依赖基础设施

### Requirement: 设备名称不进入聚合

系统 SHALL 让设备名称作为 plan 的展示元数据返回，不写入 `Device` 聚合字段。

#### Scenario: 名称传递

- **WHEN** 工厂生成 plan
- **THEN** 名称存于 plan/PO 层，`Device` 聚合不包含 name 字段
