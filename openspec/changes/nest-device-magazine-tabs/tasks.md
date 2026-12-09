## 1. 类型与分组映射

- [ ] 1.1 扩展 `MagazineView`：`indexInLayer`、`label`
- [ ] 1.2 新增 `DeviceLayerView`、`DeviceColumnView`
- [ ] 1.3 `DevicePageModel` 增加 `columns`
- [ ] 1.4 在 `mapper.ts` 按列/层分组，并按 `magazineId` 稳定生成盘匣编号
- [ ] 1.5 缺少列/层时回退到列 1 / 层 1
- [ ] 1.6 为分组与编号增加纯函数测试

## 2. 盘匣导航组件

- [ ] 2.1 新增 `MagazineExplorer.vue`：列 Tab、层 Tab、盘匣网格
- [ ] 2.2 列切换时层重置为该列第一层
- [ ] 2.3 当前列/层缺失时自动回退
- [ ] 2.4 层 Tab 支持横向滚动
- [ ] 2.5 盘匣网格只渲染当前层盘匣
- [ ] 2.6 点击盘匣发出资源选择事件

## 3. 盘匣卡片与抽屉

- [ ] 3.1 改造 `MagazinePanel.vue` 为盘匣摘要卡
- [ ] 3.2 卡片展示盘匣编号、占用/总数、开合状态
- [ ] 3.3 卡片移除主页面槽位网格
- [ ] 3.4 在 `ResourceDrawer.vue` 的盘匣分支展示槽位网格
- [ ] 3.5 抽屉保留开/关盘匣动作

## 4. 页面集成

- [ ] 4.1 `DeviceResources.vue` 使用 `MagazineExplorer` 替代平铺盘匣
- [ ] 4.2 `watch(device.id)` 重置列/层到第一列/第一层
- [ ] 4.3 刷新详情时保持仍存在的列/层选择
- [ ] 4.4 保持光驱、机械手、光盘区域不变
- [ ] 4.5 更新相关样式，避免 450 个盘匣同时渲染

## 5. 验证

- [ ] 5.1 运行 `pnpm run type:check`
- [ ] 5.2 运行变更相关文件的 ESLint
- [ ] 5.3 运行 Vite 构建
- [ ] 5.4 手工检查：6 列 Tab、15 层 Tab、每层 5 个盘匣、盘匣点击抽屉槽位
- [ ] 5.5 检查设备切换/刷新后的列层状态
- [ ] 5.6 运行 `openspec.cmd validate nest-device-magazine-tabs --strict`
