## 1. 页面类型与映射

- [x] 1.1 新增 `views/device/types.ts`：设备、页签、盘匣、槽位、光驱、机械手、光盘、选中资源、统计
- [x] 1.2 新增 `views/device/mapper.ts`：`DeviceSummary` → 设备页签
- [x] 1.3 映射 `DeviceVO` → 设备概览与转筒拓扑
- [x] 1.4 解析 `MagazineVO.slots` → 槽位占用，并映射开合状态
- [x] 1.5 映射 `DriveVO`、`RobotVO`、`DiscVO`（含盘面 `sides`）为页面模型
- [ ] 1.6 为槽位解析与设备映射增加纯函数测试

## 2. 页面组件

- [x] 2.1 新增 `DeviceHeader.vue`：刷新、同步、添加设备
- [x] 2.2 新增 `DeviceTabs.vue`：设备页签与在线状态
- [x] 2.3 新增 `DeviceOverview.vue`：设备身份、连接、激活、转筒拓扑
- [x] 2.4 新增 `DeviceStats.vue`：盘匣、槽位、光盘、光驱、机械手统计
- [x] 2.5 新增 `DeviceResources.vue`：盘匣/槽位、光驱、机械手、光盘分区
- [x] 2.6 新增 `MagazinePanel.vue`：盘匣卡片与槽位占用
- [x] 2.7 复用/改造 `DriveCard.vue`、`RobotCard.vue`、`DiscCard.vue`
- [x] 2.8 新增 `ResourceDrawer.vue`：按资源类型展示详情与动作
- [x] 2.9 新增 `AddDeviceDialog.vue`：复用现有添加设备接口

## 3. 页面组合与数据加载

- [x] 3.1 重写 `views/device/index.vue`，只负责加载状态、当前设备、选中资源与动作分发
- [x] 3.2 设备列表使用 `queryDevicesApi`
- [x] 3.3 当前设备详情使用 `queryDeviceDetailApi`，按设备 ID 缓存
- [x] 3.4 切换页签命中缓存直接渲染，未命中懒加载
- [x] 3.5 刷新按钮清空当前设备缓存并重新加载
- [x] 3.6 新增/删除/激活设备后刷新设备列表与详情

## 4. 资源动作

- [x] 4.1 盘匣开/关动作接入现有接口
- [x] 4.2 光驱抽片/收回/清障/还盘接入现有接口
- [x] 4.3 机械手移动/归位/取放/清障接入现有接口
- [x] 4.4 刻录/扫描/回迁任务接入现有任务接口；文件清理不属于设备页资源动作
- [x] 4.5 动作成功后刷新当前设备，失败展示后端错误
- [x] 4.6 未激活设备的动作入口按现有约束禁用

## 5. 样式与清理

- [x] 5.1 使用主题变量替换硬编码整页深色
- [x] 5.2 统一卡片、分区标题、统计卡、抽屉样式
- [x] 5.3 移除旧页面对 `deviceCode`、`discNo`、`discType`、`writable` 的依赖
- [x] 5.4 清理不再使用的旧页面组件引用
- [x] 5.5 保留 `three-drum` 路由与 3D 页面

## 6. 验证

- [x] 6.1 运行 `pnpm run type:check`；变更文件无类型错误，仓库存在其他历史类型错误
- [x] 6.2 运行变更相关文件的 ESLint
- [x] 6.3 运行 Vite 构建 `pnpm exec vite build --mode development`，构建通过
- [ ] 6.4 手工检查：设备切换、概览、统计、盘匣/光驱/机械手/光盘、抽屉动作、添加设备
- [ ] 6.5 检查浅色/深色主题下的可读性
- [x] 6.6 运行 `openspec.cmd validate redesign-device-page --strict`
