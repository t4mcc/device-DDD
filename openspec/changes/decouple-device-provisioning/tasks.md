## 1. 领域工厂与计划

- [x] 1.1 新增 `DeviceProvisioningPlan`（device/drives/magazines/discs/deviceName）
- [x] 1.2 新增 `DeviceProvisioningFactory`，按 `DeviceModel` 创建全部领域对象
- [x] 1.3 工厂使用 `IdGenerator` 分配 Drive/Magazine/Disc ID，并建立槽位/home 关系
- [x] 1.4 工厂不依赖 Repository/Mapper/DAO，设备名称只放 plan
- [x] 1.5 补领域工厂测试：型号数量、槽位、home、ID 唯一

## 2. 应用编排

- [x] 2.1 `CreateDeviceUseCaseImpl` 直接编排：读 PLC 型号、生成/复用设备 ID、判断是否已建档
- [x] 2.2 编排调用 `DeviceProvisioningFactory` 与 `DeviceProvisionStore`
- [x] 2.3 保存成功后发布 Device 领域事件；失败不发布
- [x] 2.4 `CreateDeviceUseCaseImpl` 保留“已存在失败”
- [x] 2.5 `RegisterDeviceUseCaseImpl` 复用 `CreateDeviceUseCaseImpl.provision(command, false)`，使用已有设备 ID
- [x] 2.6 编排代码不直接创建 Device/Drive/Magazine/Disc

## 3. 存储适配器

- [x] 3.1 新增 `DeviceProvisionStore` 领域端口（save/hasResources）
- [x] 3.2 新增 `DeviceProvisionStoreAdapter`：plan → PO → 批量 DAO 保存
- [x] 3.3 适配器直接更新 `device.device_name`，不进入 Device 聚合
- [x] 3.4 适配器 `@Transactional`，任一写入失败整体回滚
- [x] 3.5 删除 `DeviceProvisionAdapter` 中的 `Device.register/Drive.create/Magazine.load/Disc.load` 与布局循环
- [x] 3.6 幂等判断移到应用层，适配器不自行决定是否播种

## 4. 验证

- [x] 4.1 后端编译：`.\mvnw.cmd -DskipTests compile`
- [x] 4.2 运行 `device-job-case`、`device-job-trigger`、`device-job-infrastructure` 相关单测
- [x] 4.3 补/更新测试：工厂、编排服务、存储适配器、创建/注册行为一致
- [x] 4.4 确认设备名称仍直接写 `device.device_name`
- [x] 4.5 运行 `openspec validate decouple-device-provisioning`
