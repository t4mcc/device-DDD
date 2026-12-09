## 1. 后端查询契约

- [x] 1.1 在 `device-job-type` 新增 `CommonDto<T>`（`data/success/msg` 与 `ok/fail` 工厂）
- [x] 1.2 新增 `org.dxy.type.vo.device` VO：`DeviceSummaryVO`、`DeviceDetailVO`、`DeviceTopologyVO`、`DeviceColumnVO`、`DeviceLayerVO`、`DeviceMagazineVO`、`DeviceSlotVO`、`DeviceDiscVO`、`DeviceDriveVO`、`DeviceRobotVO`
- [x] 1.3 新增 `cases/port/in/QueryDeviceUseCase`：列表、详情、盘匣槽位
- [x] 1.4 新增 `QueryDeviceUseCaseImpl`：参数校验、`CommonDto` 包装、可读失败提示
- [x] 1.5 新增 `cases/port/out/DeviceQueryPort` 与基础设施 `DeviceQueryAdapter`，直接查询写侧 PO
- [x] 1.6 适配器组装 `columns → layers → magazines`，计算层内序号、全局序号、槽位数与占用数
- [x] 1.7 适配器按 `DiscPO.currentType = IN_MAGAZINE_SLOT` 组装槽位与嵌套光盘
- [x] 1.8 新增 `DeviceQueryController`：`GET /api/devices`、`GET /api/devices/{deviceId}`
- [x] 1.9 新增 `MagazineQueryController`：`GET /api/magazines/{magazineId}/slots`
- [x] 1.10 从 `DeviceController` 移除 `GET /api/devices`、`GET /api/devices/{deviceId}`、`POST /api/devices/query/discs`
- [x] 1.11 清理 `DeviceStatusQueryService`：`getStatus` 保留给 WebSocket 与 3D 快照；`getSummaries/getDiscs` 仍被测试引用，暂留但控制器不再调用
- [x] 1.12 新增 `DeviceSnapshotController`：`GET /api/devices/{deviceId}/snapshot`，供 3D 转筒页加载槽位占用
- [x] 1.13 运行 `./mvnw.cmd -pl device-job-app -am -DskipTests clean compile`

## 2. 前端接口层

- [x] 2.1 按新 VO 重写 `api/interface/deviceControl.ts` 的设备查询类型（ID 按字符串声明）
- [x] 2.2 `api/modules/deviceControl.ts` 保留列表与详情，新增 `queryMagazineSlotsApi` 与 `queryDeviceSnapshotApi`
- [x] 2.3 删除 `queryDiscsApi` 与不会再命中的 `query/status|drum|drives|robots|magazines` 函数

## 3. 设备页

- [x] 3.1 `views/device/types.ts` 改为 `DevicePageModel`（拓扑、列/层/盘匣、光驱、机械手），移除 `discs`
- [x] 3.2 `mapper.ts` 直接把 `DeviceDetailVO` 映射为页面模型，使用后端 `magazineIndex/globalMagazineIndex`
- [x] 3.3 `index.vue` 去掉光盘查询与 `discs` 传递
- [x] 3.4 `DeviceResources.vue` 移除光盘分区
- [x] 3.5 `DeviceStats.vue` 移除光盘统计卡
- [x] 3.6 删除不再使用的 `DiscCard.vue`
- [x] 3.7 `MagazineSlotsDialog.vue` 双击盘匣时调用槽位接口，展示槽位与空态
- [x] 3.8 槽位内光盘支持选中并创建刻录、扫描、回迁任务
- [x] 3.9 `MagazineExplorer.vue` 与 `MagazinePanel.vue` 使用后端盘匣序号与统计字段
- [x] 3.10 盘匣槽位弹窗加载中/失败状态可读，失败后可重试
- [x] 3.11 3D 转筒页改用快照接口与新的设备摘要字段

## 4. 验证

- [x] 4.1 后端 `clean compile` 通过
- [x] 4.2 `pnpm run type:check`：变更文件无类型错误
- [x] 4.3 变更文件 ESLint 通过
- [x] 4.4 Vite 构建通过
- [x] 4.5 接口冒烟：`GET /api/devices`、`GET /api/devices/{id}`、`GET /api/magazines/{id}/slots`、`GET /api/devices/{id}/snapshot` 均返回 200
- [x] 4.6 页面手工检查：列/层展开、盘匣序号、双击盘匣弹窗、槽位光盘动作、无光盘分区、设备 Tab 与部件折叠均正常
- [x] 4.7 运行 `openspec.cmd validate align-device-query-with-vale --strict`
