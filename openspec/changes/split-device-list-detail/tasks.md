## 1. 后端摘要列表与详情接口

- [x] 1.1 新增 `DeviceSummaryVO`：`deviceId/deviceName/model/status/activated`（`deviceName` 当前取 `model`，空时回退 `设备-{id}`）
- [x] 1.2 `DeviceStatusQueryService` 增加 `getSummaries()`，只查 `device` 表
- [x] 1.3 `DeviceController.list()` 改为返回 `List<DeviceSummaryVO>`
- [x] 1.4 `DeviceController` 新增 `GET /api/devices/{deviceId}`，返回 `DeviceStatusVO`
- [x] 1.5 清理/保留 `getAllStatuses()`，确认不再被列表接口使用
- [x] 1.6 补测试：列表不含 drives/robots/magazines；详情完整且按设备过滤

## 2. UI 两步加载与 Tab

- [x] 2.1 `deviceControl.ts` 的 `queryDevicesApi` 返回 `DeviceSummary[]`（含 `deviceName`），新增 `queryDeviceDetailApi(deviceId)`
- [x] 2.2 `useDrumAnimation.refresh()` 改为先取列表、渲染设备 Tab，再按激活 ID 取详情
- [x] 2.3 `index.vue` 用 Tab 替换设备下拉；Tab 标签显示 `deviceName`，默认激活第一个
- [x] 2.4 点击其他 Tab 只请求该设备详情，并重连 WebSocket
- [x] 2.5 刷新列表时保留仍存在的激活 Tab；删除当前设备后关闭该 Tab 并激活相邻剩余 Tab；列表为空显示空状态
- [x] 2.6 添加设备成功后刷新列表并请求新设备详情
- [x] 2.7 删除设备成功后刷新列表并请求相邻设备详情或显示空状态
- [x] 2.8 增加请求序号/当前 ID 校验，丢弃过期详情响应
- [x] 2.9 列表/详情失败分别展示错误，保留当前 Tab/设备状态符合约定

## 3. 验证

- [x] 3.1 后端编译：`.\mvnw.cmd -DskipTests compile`
- [x] 3.2 运行 `device-job-case`、`device-job-trigger`、`device-job-infrastructure` 相关单测
- [x] 3.3 UI 改动文件 scoped `vue-tsc` 通过
- [x] 3.4 UI 改动文件 ESLint 通过
- [ ] 3.5 手工验证：首屏两步加载、切换设备、添加/删除设备、实时快照更新
- [x] 3.6 运行 `openspec validate split-device-list-detail`
