## ADDED Requirements

### Requirement: 领域工厂决定资源结构

系统 SHALL 由领域工厂根据 `DeviceModel` 创建 `DeviceComposition`，其中只包含 Device、Drive、Magazine、Disc 集合，不包含设备名称。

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

### Requirement: 设备名称不属于领域产物

系统 SHALL NOT 让 `DeviceProvisioningFactory` 接收或返回设备名称；名称由应用层持有，并在保存时传给存储端口。

#### Scenario: 工厂签名

- **WHEN** 检查 `DeviceProvisioningFactory.create`
- **THEN** 参数不包含 `deviceName`，返回的 `DeviceComposition` 也不包含名称

#### Scenario: 名称传递

- **WHEN** 应用层保存建档结果
- **THEN** 应用层把 `command.deviceName()` 传给 `DeviceProvisionStore.save`
