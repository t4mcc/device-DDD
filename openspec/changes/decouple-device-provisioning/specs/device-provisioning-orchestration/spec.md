## ADDED Requirements

### Requirement: 应用层编排建档流程

系统 SHALL 由应用层用例编排设备建档：读取 PLC 型号、生成设备 ID、判断是否已建档、调用领域工厂、调用存储端口、发布事件。

#### Scenario: 添加设备

- **WHEN** 收到添加设备请求
- **THEN** 应用层生成设备 ID，读取 PLC 型号，生成 plan 并交给存储端口

#### Scenario: 重新注册

- **WHEN** 对已有设备重新注册
- **THEN** 使用已有设备 ID，复用同一编排流程

#### Scenario: 已建档

- **WHEN** 设备已存在且资源已建
- **THEN** 应用层决定跳过重复播种，存储端口不重复插入

### Requirement: 用例不直接创建领域对象

系统 SHALL NOT 在应用层或控制器中直接调用 `Device.register`、`Drive.create`、`Magazine.load`、`Disc.load` 或遍历布局。

#### Scenario: 添加设备代码路径

- **WHEN** 检查 `CreateDeviceUseCaseImpl`
- **THEN** 只负责编排，不包含磁盘/盘匣/光盘的布局计算

### Requirement: 事件在持久化后发布

系统 SHALL 在存储端口成功保存 plan 后发布 Device 领域事件。

#### Scenario: 建档成功

- **WHEN** plan 保存成功
- **THEN** 发布 `DeviceRegisteredEvent` 等聚合事件

#### Scenario: 保存失败

- **WHEN** 存储端口抛异常
- **THEN** 不发布成功事件，事务回滚
