## Context

当前 `Disc` 聚合同时承担两类职责：物理光盘的身份/位置/型号，以及某个可写表面的容量、已用空间、生命周期和禁用状态。`usedCapacity`、`status`、`disabled` 都是“盘面级”数据，却保存在整张光盘上，导致：

- 无法表达双面盘（A/B 面各自容量与状态）。
- 单面盘与双面盘共用一套字段，翻盘、封盘、禁用语义容易混淆。
- 物理光盘结构变化（位置、型号、朝上盘面）与介质写入记录变化耦合在同一个聚合里。

参考 `com.vale.hub` 的处理：`Disc` 只维护物理光盘身份、当前位置、型号和朝上盘面；`DiscSide` 作为独立聚合维护单个盘面的容量、已用空间、状态和禁用。两者通过 `DiscId` 关联。

本项目约束：光盘位置仍由 `Disc.currentLocation` 唯一权威；文件块分配与逻辑盘聚合语义不变；现有光盘数据必须回填到盘面表。

## Goals / Non-Goals

**Goals:**

- 拆分物理光盘与盘面模型，形成 `Disc` + `DiscSide` 两个聚合。
- 支持单面盘只有 A 面、双面盘有 A/B 两面；每个盘面独立容量与生命周期。
- 型号确认或扫描发现型号时，按型号创建缺失盘面。
- 刻录选盘、容量校验和写入记账改为按具体盘面处理。
- 通过 `disc_side` 表持久化，并将现有光盘回填为 A 面记录。
- 查询与界面按盘面展示容量、状态和朝上盘面。

**Non-Goals:**

- 不实现真实翻盘硬件动作；现有 `FlipProcess` 占位保持不变，只补齐朝上盘面状态模型。
- 不改变文件块分配、Next Fit 逻辑盘分配和跨盘归档规则。
- 不新增任务类型，不修改任务调度语义。
- 不在本次清理 `disc.used_capacity/status/disabled` 物理列；先保留用于回滚与兼容。
- 不自动为容量不足的盘面选择另一面或自动翻盘。

## Decisions

### 1. `Disc` 与 `DiscSide` 拆为两个聚合

`Disc` 字段：

- `DiscId discId`
- `String discCode`
- `DiscSerialNumber serialNumber`
- `DeviceId deviceId`
- `DiscModel model`
- `DiscLocation homeLocation`
- `DiscLocation currentLocation`
- `SideType faceUpSide`

`Disc` 删除 `usedCapacity`、`status`、`disabled`。删除的字段迁移到 `DiscSide`：

- `DiscSideId discSideId`
- `DiscId discId`
- `SideType side`
- `long capacity`
- `long usableCapacity`
- `long usedCapacity`
- `DiscSideStatus status`
- `boolean disabled`

两者通过 `DiscId` 引用，不做父子实体。理由：盘面有独立生命周期和独立仓储查询，且一张光盘的 A/B 面可以独立封盘、禁用和统计容量。

**备选方案：** 把 `DiscSide` 作为 `Disc` 的子实体。放弃：所有盘面操作都必须加载整张光盘，且盘面容量查询会退化为聚合内集合遍历。

### 2. 保留 `serialNumber` 在 `Disc`

Vale 的 `Disc` 没有序列号，但本项目的序列号来自底层刻录结果，标识的是物理介质而不是某个盘面。因此序列号继续保存在 `Disc`，盘面只保存容量与写入记录。

**备选方案：** 序列号放到 `DiscSide`。放弃：同一物理光盘的 A/B 面应该共享序列号，重复保存会产生不一致。

### 3. `SideType` 与 `DiscSideStatus`

新增：

- `SideType`：`A`、`B`，提供 `flip()`；单面盘只允许 `A`。
- `DiscSideStatus`：`UNUSED`、`WRITING`、`FULL`、`CLOSED`、`ABNORMAL`。

状态迁移：

- `UNUSED -> WRITING / FULL / CLOSED / ABNORMAL`
- `WRITING -> FULL / CLOSED / ABNORMAL`
- `FULL -> CLOSED / ABNORMAL`
- `CLOSED -> ABNORMAL`
- `ABNORMAL -> UNUSED`（维护复位）

`DiscSide.addUsedCapacity(bytes)`：写入后自动进入 `WRITING`，写满进入 `FULL`；`close()` 进入 `CLOSED`；`markAbnormal()` 进入 `ABNORMAL`。

### 4. `DiscModel` 增加盘面数量与单面容量

`DiscModel` 增加：

- `int sideCount`
- `capacityPerSide()`
- `usableCapacityPerSide()`
- `sides()`：单面返回 `[A]`，双面返回 `[A, B]`

现有型号全部按 `sideCount=1` 处理；新增 `BD_R_200G` 作为双面型号示例，容量 200GB、每面 100GB，可写容量按现有比例推导。

`Disc.confirmSpec(model)` 只记录型号并校正朝上盘面：单面盘强制 `A`；已确认型号时只允许切换到盘面数量相同的型号，避免已有盘面失效。

### 5. 盘面创建由应用层编排

领域层不注入仓储。新增应用层 `DiscSideProvisioner`：

- 输入 `Disc` 与 `DiscModel`。
- 按 `model.sides()` 查询缺失盘面。
- 为缺失盘面创建 `DiscSide`，容量来自型号。
- 幂等：已存在的盘面不重建、不覆盖已用容量。

触发点：

- 人工确认型号（`ConfirmDiscMediaUseCase`）。
- 扫描结果首次带回型号（`ScanProcess`）。
- 历史数据迁移（Flyway 回填）。

**备选方案：** 在 `Disc.confirmSpec` 内直接创建盘面。放弃：聚合不应依赖 ID 生成与盘面仓储。

### 6. 扫描结果按盘面表达

`DiscScanResult` 将 `DiscStatus status` 改为 `DiscSideStatus sideStatus`。扫描流程：

1. 读取 `Disc`，确认当前朝上盘面。
2. 若结果带回型号，调用 `Disc.confirmSpec(model)` 并确保盘面存在。
3. 将 `sideStatus` 应用到朝上盘面，而不是整张光盘。
4. `ScanCompletedEvent` 携带 `side` 与 `sideStatus`。

**备选方案：** 保留 `DiscStatus` 并映射到盘面状态。放弃：会继续把盘面状态当成整盘状态，双面盘无法独立表达。

### 7. 刻录按盘面选择与记账

新增 `DiscSideTarget`（`Disc` + `DiscSide`）：

- `usableCapacity()`、`remainingCapacity()`、`isWritable()`、`recordUsed(bytes)` 全部委托盘面。
- 选盘时以 `disc.faceUpSide` 对应盘面为准，过滤条件为“盘面可写且剩余容量满足逻辑盘需求”。
- `LogicalDiscBurnCoordinator` 的 `ResourcePair` 增加 `SideType` 或在执行时读取 `Disc.faceUpSide`；`recordPhysicalDiscUsage` 将写入字节记到该盘面并封盘。
- `BurnSpec` 不新增盘面字段：朝上盘面已经持久化在 `Disc`，执行时读取即可。

**备选方案：** 在 `BurnSpec` 中固定 `SideType`。放弃：任务创建时盘面可能尚未扫描确认，且会增加对外 DTO 变更。

### 8. 持久化与历史数据

新增 `disc_side` 表：

```text
id, disc_id, side, capacity, usable_capacity, used_capacity,
status, disabled, create_time, update_time
unique(disc_id, side)
```

迁移：

- 对已有 `disc.model` 非空的光盘，创建 A 面记录。
- 容量按 `DiscModel` 计算；`used_capacity` 沿用旧列；`disabled` 沿用旧列。
- `status` 映射：`BLANK -> UNUSED`、`UNFINALIZED -> WRITING`、`FINALIZED -> CLOSED`、`DAMAGED -> ABNORMAL`；`UNKNOWN` 或型号为空时不创建盘面。
- 旧列 `disc.used_capacity/status/disabled` 暂时保留，`DiscPO` 不再映射；后续单独迁移删除。

`DiscRepository` 仍以光盘聚合为单位；可用性筛选改为“光盘位置/型号条件 + 盘面批量查询”，由应用层组合。

### 9. 查询与界面

`DiscVO` 增加 `faceUpSide` 与 `List<DiscSideVO>`；顶层 `usedCapacity/status/disabled` 标记为兼容字段或移除，界面改为读取盘面数据。`DeviceStatusQueryService` 批量加载盘面，避免 N+1。

## Risks / Trade-offs

- **[数据映射不完整]** 旧状态无法完全表达盘面语义 → 按固定映射回填，未能映射的记录保持无盘面，后续人工确认型号后自动补建。
- **[查询复杂度上升]** 光盘可用性需要同时查 `disc` 与 `disc_side` → 使用批量 `listByDiscIds`，在应用层组合，避免逐盘查询。
- **[双面硬件未实现]** 模型支持 A/B，但翻盘硬件仍为占位 → 明确 Non-Goal；扫描/刻录只处理当前朝上盘面。
- **[状态 API 变化]** `DiscStatus` 被 `DiscSideStatus` 替代，前端和事件字段需要同步 → 在迁移中保留兼容映射，分阶段切换。
- **[旧列漂移]** 兼容期同时存在旧列与新表 → `DiscPO` 停止读写旧列，迁移脚本只回填，后续单独删除。
- **[选面歧义]** 同一光盘可能有多个可写盘面 → 当前只按 `faceUpSide` 选择，避免隐式翻盘。

## Migration Plan

1. 新增 `SideType`、`DiscSideStatus`、`DiscSideId`、`DiscSide` 与 `DiscSideRepository`。
2. 重构 `Disc`、`DiscModel`、`DiscScanResult`，删除盘面级字段。
3. 新增 `disc_side` 表与回填迁移；新增 `DiscSidePO`/Mapper/Service/Converter/Repository。
4. 新增 `DiscSideProvisioner`，接入确认介质与扫描流程。
5. 改造刻录选盘、容量校验、写入记账与逻辑盘物理回写。
6. 改造 `DiscVO` 与查询服务，同步前端。
7. 编译、测试、启动验证；旧列保留，回滚时恢复 `Disc` 旧字段读取即可。

## Open Questions

- `BD_R_200G` 是否进入正式型号目录，还是仅作为双面结构测试型号？
- 人工批量确认介质时，双面盘是确认当前朝上盘面，还是同时确认 A/B 两面？
- 后续是否需要自动翻盘以选择容量足够的另一面？本次按 Non-Goal 处理。
