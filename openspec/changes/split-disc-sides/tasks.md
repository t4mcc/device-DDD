## 1. 领域模型

- [x] 1.1 新增 `SideType` 值对象：`A`/`B`、`flip()`，单面盘只允许 A
- [x] 1.2 新增 `DiscSideStatus`：`UNUSED`/`WRITING`/`FULL`/`CLOSED`/`ABNORMAL` 与受控迁移方法
- [x] 1.3 新增 `DiscSideId` 值对象
- [x] 1.4 新增 `DiscSide` 聚合：`discSideId`、`discId`、`side`、`capacity`、`usableCapacity`、`usedCapacity`、`status`、`disabled`
- [x] 1.5 在 `DiscSide` 实现 `create`、`load`、`addUsedCapacity`、`close`、`disable`、`enable`、`applyScanStatus`、`transitionTo`、`remainingCapacity`、`isWritable`、`isClosed`、`isAbnormal`
- [x] 1.6 扩展 `DiscModel`：`sideCount`、`capacityPerSide()`、`usableCapacityPerSide()`、`sides()`，并新增双面型号 `BD_R_200G`
- [x] 1.7 重构 `Disc`：删除 `usedCapacity`、`status`、`disabled`，新增 `faceUpSide`
- [x] 1.8 在 `Disc` 实现 `confirmSpec`（只确认型号与朝上盘面）、`confirmFlipped`、`isFaceUp`、`sideCount`、`isDoubleSided`、`isSingleSided`
- [x] 1.9 从 `Disc` 移除盘面级行为：`addUsedCapacity`、`finalizeBurn`、`markDamaged`、`disable`、`enable`、`applyScanResult` 中的状态/容量写入
- [x] 1.10 将 `DiscScanResult.status` 改为 `DiscSideStatus sideStatus`
- [x] 1.11 新增 `DiscSideTarget`（物理光盘 + 盘面），委托容量、剩余空间、可写性与写入记账
- [x] 1.12 新增 `DiscSideRepository` 端口：`listByDiscId`、`findByDiscIdAndSide`、`listByDiscIds`、`save`
- [x] 1.13 保留 `DiscStatus` 兼容映射或标记废弃；确认领域内不再以整盘状态表达介质生命周期

## 2. 持久化与迁移

- [x] 2.1 新增 `DiscSidePO`、`DiscSideMapper`、`DiscSideService`
- [x] 2.2 新增 `DiscSideConverter` 与 `DiscSideRepositoryImpl`
- [x] 2.3 新增 Flyway 迁移：创建 `disc_side` 表，包含 `(disc_id, side)` 唯一键与状态索引
- [x] 2.4 在同一迁移中回填已有光盘 A 面：型号非空才创建，容量由型号推导，已用容量/禁用沿用旧列
- [x] 2.5 实现旧状态映射：`BLANK -> UNUSED`、`UNFINALIZED -> WRITING`、`FINALIZED -> CLOSED`、`DAMAGED -> ABNORMAL`；`UNKNOWN` 不创建盘面
- [x] 2.6 从 `DiscPO` 删除 `usedCapacity`、`disabled`、`status` 映射；保留数据库旧列用于兼容与回滚
- [x] 2.7 改造 `DiscConverter`，只映射物理光盘字段
- [x] 2.8 改造 `DiscRepositoryImpl` 的可用盘查询：只按设备、位置、型号等物理条件筛选，盘面可写性由盘面数据组合判断
- [x] 2.9 确认 `disc_side` 批量查询可避免逐盘 N+1

## 3. 应用层：盘面创建与扫描

- [x] 3.1 新增 `DiscSideProvisioner`：按型号补齐缺失盘面，幂等且不覆盖已有盘面
- [x] 3.2 改造 `ConfirmDiscMediaUseCaseImpl`：确认型号后调用盘面创建，状态写入目标盘面
- [x] 3.3 调整 `ConfirmDiscMediaCommand`/DTO：状态改为 `DiscSideStatus`，增加可选 `SideType`（默认朝上盘面）
- [x] 3.4 改造 `ScanProcess`：扫描型号发现时确认型号并补齐盘面，扫描状态应用到当前朝上盘面
- [x] 3.5 改造 `ScanResultTransactionService`：只处理朝上盘面的状态与容量，不修改整盘状态
- [x] 3.6 调整 `ScanCompletedEvent`：携带 `side` 与 `sideStatus`
- [x] 3.7 清理 `DiscStatus` 在扫描/确认链路中的使用

## 4. 应用层：刻录与资源选择

- [x] 4.1 改造 `LogicalDiscBurnCoordinator`：选择 `DiscSideTarget`，以朝上盘面判断可写性与剩余容量
- [x] 4.2 改造容量过滤：`disc.getUsableCapacity()`/`usedCapacity` 替换为盘面容量
- [x] 4.3 改造 `recordPhysicalDiscUsage`：写入字节记到朝上盘面并封盘
- [x] 4.4 改造 `BurnProcessActions`/`TaskResourceResolver`/`ExplicitResourcePolicy`：刻录前校验朝上盘面可写
- [x] 4.5 确认 `BurnSpec` 不新增盘面字段，执行期通过 `Disc.faceUpSide` 解析盘面
- [x] 4.6 接入 `Disc.confirmFlipped` 的调用边界；`FlipProcess` 仍保持占位，不实现硬件翻盘

## 5. 查询、接口与前端

- [x] 5.1 新增 `DiscSideVO`，包含盘面、容量、已用容量、状态、禁用
- [x] 5.2 改造 `DiscVO`：增加 `faceUpSide` 与盘面列表，移除/标记整盘容量与状态字段
- [x] 5.3 改造 `DeviceStatusQueryService`：批量加载盘面并组装 VO
- [x] 5.4 同步前端光盘类型与光盘卡片字段，按当前盘面状态展示可写性
- [x] 5.5 检查确认介质、扫描结果、光盘列表相关接口的状态字段兼容性

## 6. 验证

- [x] 6.1 为 `DiscSide` 补充状态迁移与容量记账测试
- [x] 6.2 为 `Disc` 补充单面/双面型号、朝上盘面、翻盘校验测试
- [x] 6.3 为 `DiscSideProvisioner` 补充幂等创建测试
- [x] 6.4 为刻录选盘补充“朝上盘面容量不足不选盘”的测试
- [x] 6.5 为 `DiscSideConverter` 补充 PO 往返映射测试
- [x] 6.6 运行 `.\mvnw.cmd -pl device-job-app -am -DskipTests clean compile`
- [x] 6.7 运行 `openspec.cmd validate split-disc-sides --strict`
- [x] 6.8 启动后端并确认 Flyway V75、`disc_side` 表创建与查询装配正常；开发库当前无已登记型号光盘，回填 0 行
