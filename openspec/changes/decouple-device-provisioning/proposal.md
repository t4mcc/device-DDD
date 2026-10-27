## Why

`DeviceProvisionAdapter` 现在同时承担用例编排（读 PLC、判断是否已建档）、领域创建（Device/Drive/Magazine/Disc 的布局与槽位）和 DAO 持久化（批量写各表、直接改 `device_name`）。它既像用例、又像工厂、还像 DAO，边界混乱，无法单独测试，也容易让基础设施层决定领域结构。

正确边界应是：**应用层编排、领域层决定怎么创建、基础设施只负责存**。

## What Changes

- 新增领域工厂 `DeviceProvisioningFactory` 与 `DeviceProvisioningPlan`：
  - 根据 `DeviceModel` 决定 Device/Drive/Magazine/Disc 的数量、槽位与 home 位置；
  - 返回待持久化的聚合集合与设备名称，不访问数据库。
- 编排直接放在 `CreateDeviceUseCaseImpl`（不额外引入编排 Service）：
  - 读 PLC 型号、生成设备 ID、判断是否已建档；
  - 调用领域工厂生成 plan；
  - 调用存储端口保存；
  - 发布 Device 领域事件。
- `RegisterDeviceUseCaseImpl` 复用 `CreateDeviceUseCaseImpl` 的包内 `provision(command, false)`，只保留“已有设备重新注册”语义。
- `DeviceProvisionPort` 收敛为存储端口（或新增 `DeviceProvisionStore`）：
  - `save(DeviceProvisioningPlan)` 只做 PO 转换与批量写入；
  - 不再包含任何 `Device.register`、`Drive.create`、`Magazine.load`、`Disc.load` 或布局循环。
- 设备名称继续直接写 `device.device_name`，不进入 Device 聚合。
- 保持现有数据库表和对外接口不变；**BREAKING** 仅限内部模块依赖。

## Capabilities

### New Capabilities

- `device-provisioning-orchestration`: 应用层编排设备建档流程。
- `device-provisioning-domain-factory`: 领域工厂决定设备资源结构与创建规则。
- `device-provisioning-storage`: 基础设施只负责 plan → PO 的持久化。

### Modified Capabilities

<!-- openspec/specs/ 当前为空，无既有主规格需要修改 -->

## Impact

- `device-job-domain`：新增 `DeviceProvisioningFactory`、`DeviceProvisioningPlan`、`DeviceProvisionStore` 端口。
- `device-job-case`：新增 `ProvisionDeviceUseCase` 编排；`CreateDeviceUseCase`/`RegisterDeviceUseCase` 改为委托。
- `device-job-infrastructure`：`DeviceProvisionAdapter` 改为纯存储适配器；移除布局/工厂逻辑。
- `device-job-trigger`：控制器接口不变。
- 测试：领域工厂布局/ID/槽位、应用编排、存储适配器映射；现有建档行为不变。
