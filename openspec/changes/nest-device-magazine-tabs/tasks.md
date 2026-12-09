## 1. 类型与分组映射

- [x] 1.1 后端盘匣 VO 提供 `magazineIndex/globalMagazineIndex`，页面模型映射为 `indexInLayer/globalIndex`
- [x] 1.2 新增 `DeviceLayerView`、`DeviceColumnView`
- [x] 1.3 `DevicePageModel` 增加 `columns`
- [x] 1.4 后端按列/层分组，并按 `magazineNo` 稳定生成盘匣编号
- [x] 1.5 缺少列/层时回退到列 1 / 层 1
- [x] 1.6 分组与编号由后端承担，前端 mapper 直接映射

## 2. 盘匣导航组件

- [x] 2.1 `MagazineExplorer.vue`：列展开层、层展开盘匣
- [x] 2.2 展开另一列时默认展开该列第一层
- [x] 2.3 当前列/层缺失时自动回退
- [x] 2.4 再次点击已展开的列/层收起
- [x] 2.5 盘匣网格只渲染当前展开层的盘匣
- [x] 2.6 点击盘匣发出资源选择事件

## 3. 盘匣卡片与槽位弹窗

- [x] 3.1 `MagazinePanel.vue` 为盘匣摘要卡
- [x] 3.2 卡片展示盘匣编号、占用/总数、开合状态
- [x] 3.3 卡片不展开槽位网格，提示双击查看槽位
- [x] 3.4 `MagazineSlotsDialog.vue` 双击盘匣时按需查询槽位
- [x] 3.5 弹窗保留开/关盘匣与刻录/扫描/回迁动作

## 4. 页面集成

- [x] 4.1 `DeviceResources.vue` 使用 `MagazineExplorer`，盘匣/光驱/机械手部件可展开收起
- [x] 4.2 切换设备时重置为第一列/第一层与默认展开状态
- [x] 4.3 刷新详情时保持仍存在的列/层展开状态
- [x] 4.4 保持光驱、机械手区域不变
- [x] 4.5 页面不一次渲染 450 个盘匣

## 5. 验证

- [x] 5.1 运行 `pnpm run type:check`：变更文件无类型错误
- [x] 5.2 运行变更相关文件的 ESLint
- [x] 5.3 运行 Vite 构建
- [x] 5.4 手工检查：6 列、15 层、每层 5 个盘匣、双击盘匣打开槽位弹窗
- [x] 5.5 检查设备切换/刷新后的列层状态
- [x] 5.6 运行 `openspec.cmd validate nest-device-magazine-tabs --strict`
