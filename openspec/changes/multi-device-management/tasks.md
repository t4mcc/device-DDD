## 1. 数据模型与迁移

- [x] 1.1 `Magazine` 聚合增加 `DeviceId deviceId`，更新 `create/load`
- [x] 1.2 `MagazinePO`、`MagazineViewPO` 增加 `deviceId`，更新 `MagazineConverter`
- [x] 1.3 `MagazineRepository.findByCoordinate`、`DiscRepository.findByPosition` 增加 `DeviceId` 参数
- [x] 1.4 更新建档、Burn/Scan/Migrate、Pick/Recover 等所有坐标查询调用点
- [x] 1.5 新增 SQL 迁移：`magazine`/`magazine_view` 增加 `device_id` 并回填 `1`

## 2. 设备隔离建档与查询

- [x] 2.1 `DeviceProvisionAdapter` 移除全局 `firstProvision`，改为按 `deviceId` 判断是否已播种
- [x] 2.2 盘匣/光盘/光驱 ID 改用 `IdGenerator` 分配，保证多设备唯一
- [x] 2.3 设备 1 重新注册不重复播种；新设备按自身型号完整建档
- [x] 2.4 `DeviceStatusQueryService.getMagazines/getRobots` 按 `deviceId` 过滤
- [x] 2.5 `MagazineViewPO`/`RobotArmViewPO` 建档时写入真实 `deviceId`
- [x] 2.6 补双设备测试：资源 ID 不重叠、快照不串设备
- [x] 2.7 新增 6×12×5×12 型号配置（360 盘匣 / 4320 光盘位；PLC 型号码待确认）
- [x] 2.8 确认设备列表返回的 `layout`/`magazines` 与目标几何一致

## 3. 设备生命周期接口

- [x] 3.1 `GET /api/devices` 返回完整 `DeviceStatusVO`（drives/robots/转筒结构/magazines 槽位），作为唯一读取接口
- [x] 3.2 新增 `CreateDeviceUseCase`：设备已存在失败，PLC 型号读取后建档
- [x] 3.3 新增领域端口 `DeviceLifecyclePort` 与 `DeleteDeviceUseCase`
- [x] 3.4 `TaskRepository` 增加按设备查询活动任务的方法，删除前校验 `RUNNING`/`PENDING`
- [x] 3.5 删除前校验 `Device.lockOwnerTaskId == null`
- [x] 3.6 新增 `DeviceLifecycleAdapter`：同一事务删除 device/drive/magazine/disc 与全部台账视图
- [x] 3.7 `DeviceController` 增加 `GET /api/devices`、`POST /api/devices`、`DELETE /api/devices/{deviceId}`
- [x] 3.8 补用例测试：重复添加失败、忙碌设备删除失败、删除后资源清空
- [x] 3.9 保留 `/api/devices/query/*` 为内部兼容接口，但设备页不再使用

## 4. UI 设备管理

- [x] 4.1 `deviceControl.ts` 增加设备列表/创建/删除 API 与类型
- [x] 4.2 `index.vue` 增加设备下拉/列表、`添加设备`、`删除设备` 按钮（无 `disabled`）
- [x] 4.3 `useDrumAnimation.ts` 移除硬编码 `DEVICE_ID=1`，改为接收当前 `deviceId` 引用
- [x] 4.4 切换设备时重建 `magazineIds`/`slotDiscIds`/`driveIds` 查表并清空动画队列
- [x] 4.5 光驱相关请求改用快照 `drives[].driveId`，不再用 `selectedDrive + 1`
- [x] 4.6 切换设备时 `DeviceStreamClient.connect(newId)` 重连并重订阅
- [x] 4.7 添加成功后刷新列表并切到新设备
- [x] 4.8 删除成功后关闭通道、清空场景与状态并刷新列表
- [x] 4.9 添加/删除失败只展示后端错误，保留当前设备状态
- [x] 4.10 设备页首屏与刷新只调用 `GET /api/devices`，移除对 `/query/status|drum|drives|robots|magazines|discs` 的调用
- [x] 4.11 按列表项中的 6×12×5×12 结构渲染列/层/盘匣/盘位控件

## 5. 验证

- [ ] 5.1 执行数据库迁移并确认设备 1 资源可用（脚本已生成，需数据库环境执行）
- [x] 5.2 后端编译：`.\mvnw.cmd -DskipTests compile`
- [x] 5.3 运行 `device-job-case`、`device-job-trigger`、`device-job-infrastructure` 相关单测
- [x] 5.4 UI 改动文件 scoped `vue-tsc` 通过
- [x] 5.5 UI 改动文件 ESLint 通过
- [ ] 5.6 手工验证：添加第二台设备、切换设备、删除忙碌/空闲设备、快照隔离
- [x] 5.7 运行 `openspec validate multi-device-management`
- [x] 5.8 核对目标设备为 6 列 × 12 层 × 5 盘匣 × 12 盘（360 盘匣 / 4320 光盘位）
