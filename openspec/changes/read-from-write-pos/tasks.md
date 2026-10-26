## 1. 删除读模型类型与投影

- [x] 1.1 删除 `RobotArmViewPO`、`DrumViewPO`、`MagazineViewPO`、`DiscLocationViewPO`、`DriveLedgerViewPO`、`TaskStatusViewPO`
- [x] 1.2 删除对应 6 个 View Mapper、Service、ServiceImpl
- [x] 1.3 删除 `RobotArmViewListener`、`DrumViewListener`、`MagazineViewListener`、`DiscLocationViewListener`、`DriveLedgerViewListener`、`TaskStatusViewListener`
- [x] 1.4 `AlarmViewPO` 重命名为 `AlarmPO`，`AlarmViewListener` 改为写 `AlarmPO`
- [x] 1.5 `DeviceProvisionAdapter` 移除全部视图播种逻辑（robot/drive/magazine/disc view）
- [x] 1.6 `DeviceLifecycleAdapter` 只删除 `device/drive/magazine/disc` 与告警，不再删除视图

## 2. 读侧改为查询写 PO

- [x] 2.1 `DeviceStatusQueryService` 改为注入 `DeviceService`/`DriveService`/`MagazineService`/`DiscService`
- [x] 2.2 `getStatus` 从 `DevicePO` 组装设备、转筒与布局字段
- [x] 2.3 光驱列表改为查询 `DrivePO` 并映射 `DriveStatusVO`
- [x] 2.4 机械手改为从 `DevicePO.robot*` 字段组装，推导或保留 `zPosition`
- [x] 2.5 盘匣列表改为查询 `MagazinePO`，解析 `slots` 组装槽位
- [x] 2.6 光盘列表改为查询 `DiscPO`，按位置字段组装 `DiscStatusVO`
- [x] 2.7 `getAllStatuses`（设备列表）复用新的 PO 组装逻辑

## 3. 告警写模型

- [x] 3.1 `AcknowledgeAlarmUseCaseImpl` 更新 `alarm.acknowledged`（不再空操作）
- [x] 3.2 告警写入监听器/服务只操作 `AlarmPO`/`alarm`
- [x] 3.3 检查告警相关测试与调用方，移除 `AlarmView` 命名依赖

## 4. 数据库迁移

- [x] 4.1 新增迁移：`DROP TABLE robot_arm_view/drum_view/magazine_view/disc_location_view/device_position_view/task_status_view`
- [x] 4.2 `alarm_view` 重命名为 `alarm`（保留数据）
- [x] 4.3 确认迁移后写侧表结构不变

## 5. 验证

- [x] 5.1 后端编译：`.\mvnw.cmd -DskipTests compile`
- [x] 5.2 运行 `device-job-case`、`device-job-trigger`、`device-job-infrastructure` 相关单测
- [x] 5.3 补/更新 `DeviceStatusQueryService` 测试：写 PO 组装设备/光驱/机械手/盘匣/光盘
- [x] 5.4 全局搜索确认无 `*ViewPO`/`*ViewService`/`*_view` 引用（迁移脚本除外）
- [ ] 5.5 手工验证设备快照、盘匣槽位、光驱/机械手/转筒读取
- [x] 5.6 运行 `openspec validate read-from-write-pos`
