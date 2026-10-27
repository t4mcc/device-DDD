## Context

当前 `DeviceProvisionAdapter` 同时承担：

1. **用例编排**：判断设备是否已建档、读取型号、决定是否播种；
2. **领域创建**：`Device.register`、`Drive.create`、`Magazine.load`、`Disc.load`，以及列/层/盘匣/槽位布局；
3. **基础设施持久化**：批量写 `device/drive/magazine/disc`，直接更新 `device_name`。

它既像用例、又像工厂、还像 DAO。领域层没有“设备如何由型号组成”的表达，应用层也没有清晰的建档编排。

## Goals / Non-Goals

**Goals:**

- 应用层只做编排：读 PLC、生成 ID、判断幂等、调用工厂与存储、发事件。
- 领域工厂决定设备资源结构（Drive/Magazine/Disc 数量、槽位、home）。
- 基础设施只做 plan → PO → DAO 的保存。
- 保持现有 HTTP 接口、数据库表和行为不变。

**Non-Goals:**

- 不改变 `DeviceModel` 型号配置本身。
- 不引入新的设备聚合字段（设备名称仍只存 PO）。
- 不改变任务调度/PLC 交互。
- 不做异步建档或分页。

## Decisions

### 1. 领域工厂：`DeviceProvisioningFactory`

位于领域层（如 `org.dxy.domain.service`）：

```java
DeviceProvisioningPlan create(long deviceId, String deviceName,
                              String ip, Integer port, DeviceModel model);
```

职责：

- 使用 `DeviceModel` 计算 1 个 Device、N 个 Drive、columns×layers×magazines 个 Magazine、
  magazine×slots 个 Disc；
- 用 `IdGenerator` 为 Drive/Magazine/Disc 分配 ID；
- 建立 Magazine 槽位 → Disc、Disc.homeLocation → 盘匣槽位；
- 只构造领域对象，不访问 Repository/Mapper/DAO。

`DeviceProvisioningPlan`：

```java
record DeviceProvisioningPlan(
    Device device,
    List<Drive> drives,
    List<Magazine> magazines,
    List<Disc> discs,
    String deviceName
) {}
```

设备名称是展示元数据，不进入 `Device` 聚合。

### 2. 应用编排：`CreateDeviceUseCaseImpl`

编排直接放在 `CreateDeviceUseCaseImpl`，不再额外引入 `DeviceProvisioningService`：

1. 决定设备 ID（添加时 `IdGenerator` 生成；重新注册时用已有 ID）；
2. 读取 PLC 型号（`DeviceExecution.readDeviceModel`）；
3. 通过 `DeviceRepository`/`DeviceProvisionStore.hasResources` 判断是否已建档；
4. 调用 `DeviceProvisioningFactory.create(...)`；
5. 调用 `DeviceProvisionStore.save(plan)`；
6. 保存后发布 Device 事件。

`CreateDeviceUseCase.execute` 走 `requireNew=true`；`RegisterDeviceUseCaseImpl` 复用同类的包内 `provision(command, false)`，只保留“已有设备重新注册”语义，不重复编排代码。

### 3. 存储端口：`DeviceProvisionStore`

领域端口：

```java
void save(DeviceProvisioningPlan plan);
boolean hasResources(long deviceId);
```

基础设施 `DeviceProvisionStoreAdapter`：

- plan 中的 Device/Drive/Magazine/Disc 通过 Converter 映射为 PO；
- 使用 `DeviceService/DriveService/MagazineService/DiscService` 批量写入；
- 更新 `device.device_name`；
- `@Transactional` 保证原子性；
- **不再**调用 `Device.register/Drive.create/Magazine.load/Disc.load`，不遍历布局。

### 4. 幂等边界

- “是否已建档”由应用层决定；存储适配器不自行判断是否播种。
- `hasResources(deviceId)` 只作为查询，不产生写入。
- 重新注册已建档设备：应用层可跳过资源重建，仅更新设备/名称。

### 5. 事件

- 工厂只创建聚合并产生聚合事件；应用层在 `save(plan)` 成功后统一 `pullEvents` 发布。
- 保存失败不发布成功事件，事务回滚。

## Risks / Trade-offs

- Plan 会一次性持有数千个 Disc 对象 → 当前实现本身已构建 List，内存行为不变；后续可改分批计划。
- `IdGenerator` 放在工厂内会让领域依赖 ID 端口 → 使用领域端口而非基础设施实现，可测试。
- `DeviceProvisionStore` 同时承担查询（exists）和写入 → 若后续 CQRS 拆分可再拆读端口。
- 重新注册与添加的差异仍由两个用例表达 → 共享编排服务，避免重复。

## Migration Plan

1. 新增领域工厂、plan、存储端口与适配器。
2. 新增应用编排服务，改造 `CreateDeviceUseCaseImpl`/`RegisterDeviceUseCaseImpl`。
3. 删除 `DeviceProvisionAdapter` 中的创建/布局逻辑，改为纯 plan 保存。
4. 保持控制器与数据库不变；跑现有建档/测试验证行为一致。

## Open Questions

- 是否需要把设备名称作为 plan 的独立字段还是放进设备元数据对象。
- 后续大批量型号是否要改成“分批 plan + 分批保存”。
