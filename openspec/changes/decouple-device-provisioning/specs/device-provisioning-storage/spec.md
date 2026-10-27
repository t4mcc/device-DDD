## ADDED Requirements

### Requirement: 存储端口只保存 plan

系统 SHALL 让 `DeviceProvisionStore` 只接收 `DeviceComposition` 与应用层传入的 `deviceName`，负责 PO 转换、批量写入与名称更新，不负责决定资源结构。

#### Scenario: 保存计划

- **WHEN** 应用层调用 `save(composition, deviceName)`
- **THEN** 适配器把 composition 中的 Device/Drive/Magazine/Disc 映射为 PO 并批量写入

#### Scenario: 设备名称

- **WHEN** 应用层传入 deviceName
- **THEN** 适配器直接更新 `device.device_name`

### Requirement: 基础设施不创建领域对象

系统 SHALL NOT 在存储适配器中调用 `Device.register`、`Drive.create`、`Magazine.load`、`Disc.load` 或遍历布局。

#### Scenario: 添加设备

- **WHEN** 检查 `DeviceProvisionStoreAdapter`
- **THEN** 只看到 composition → PO → DAO 的映射与批量保存

### Requirement: 事务与幂等

系统 SHALL 在同一事务内保存 plan；应用层判断是否已建档，适配器不得自行改变幂等语义。

#### Scenario: 保存失败

- **WHEN** 任一表批量写入失败
- **THEN** 整个事务回滚，不留下部分设备资源

#### Scenario: 重复保存

- **WHEN** 应用层未重复调用（已建档跳过）
- **THEN** 适配器按 plan 保存，不自行决定是否播种
