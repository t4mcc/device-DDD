## Context

当前设备页把 `DeviceVO.magazines` 直接平铺：当前设备是 6 列 × 15 层 × 5 个盘匣，共 450 个盘匣。页面一次创建 450 个盘匣卡片，每个卡片再展开 12 个槽位，结果：

- 页面极长，首屏几乎只有盘匣。
- 所有盘匣标题都显示“列 1 / 层 1”，因为 `MagazineVO` 只有 `columnNo/layerNo`，没有盘匣序号。
- 槽位里的长光盘 ID 溢出卡片。

用户希望改成嵌套 Tab：列 → 层 → 盘匣，只展示到盘匣层级。

## Goals / Non-Goals

**Goals:**

- 第一层 Tab 展示 6 列。
- 第二层 Tab 展示当前列的 15 层。
- 内容区只展示当前列/层下的 5 个盘匣卡片。
- 盘匣卡片展示编号、占用/总数、开合状态。
- 槽位明细移动到资源详情抽屉。
- 设备切换/刷新时重置到第一列/第一层。
- 保持现有设备概览、统计、光驱、机械手、光盘区域不变。

**Non-Goals:**

- 不新增或修改后端接口。
- 不在主页面继续展开槽位网格。
- 不实现盘匣的虚拟滚动或后端分页。
- 不改变槽位占用字符串的解析规则。

## Decisions

### 1. 数据映射增加列/层/盘匣三层结构

新增页面模型：

```ts
interface MagazineView {
  id: number;
  column: number;
  layer: number;
  indexInLayer: number;
  label: string; // 盘匣 1
  open: boolean;
  slots: SlotView[];
  occupied: number;
  total: number;
}

interface DeviceLayerView {
  index: number;
  magazines: MagazineView[];
}

interface DeviceColumnView {
  index: number;
  layers: DeviceLayerView[];
}
```

`DevicePageModel` 增加 `columns: DeviceColumnView[]`，同时保留扁平 `magazines` 供统计和资源选择使用。

分组规则：

- 按 `columnNo` 分组，缺省为 1。
- 列内按 `layerNo` 分组，缺省为 1。
- 层内按 `magazineId` 稳定排序，生成 `indexInLayer`，标签为 `盘匣 N`。
- 排序按数字升序。

**备选方案：** 直接在组件里从扁平数组 `filter`。放弃：每次切换 Tab 都重复扫描 450 条，逻辑也会散落。

### 2. 第一层列为 Tab，第二层层为 Tab

新增 `MagazineExplorer.vue`（或改造 `DeviceResources`）内部维护：

- `activeColumn: number`
- `activeLayer: number`

行为：

- 列 Tab 切换时，层重置为该列第一层。
- 层 Tab 切换只更新盘匣网格。
- `device.id` 变化时重置到第一列/第一层。
- 当前列/层不存在时回退到第一个可用值。

### 3. 盘匣卡片只做摘要

`MagazinePanel.vue` 改为紧凑卡片：

- 标题：`盘匣 N`
- 元信息：`占用 / 总数`、开合状态
- 不再渲染槽位网格
- 双击整卡打开盘匣槽位弹窗

槽位网格移动到 `MagazineSlotsDialog.vue`，保持原有槽位查看与光盘动作能力。

### 4. 性能

主内容区一次只渲染当前层 5 个盘匣卡片，不再渲染 450 个盘匣和 5400 个槽位按钮。

### 5. 状态重置

- 设备切换：`DeviceResources` 通过 `watch(() => props.device.id)` 重置列/层。
- 刷新设备详情：如果当前列/层仍存在，保持不变；不存在则回退。
- 弹窗打开/关闭不改变列/层选择。

## Risks / Trade-offs

- **[列/层缺失]** 旧数据可能没有 `columnNo/layerNo` → 按 1 回退分组，保证不丢盘匣。
- **[盘匣序号不稳定]** 同层盘匣没有后端序号 → 按 `magazineId` 排序生成序号；后端补字段后可替换。
- **[槽位查看路径变长]** 槽位从主页面移到弹窗 → 盘匣卡片必须提示“双击查看槽位”。
- **[列/层过多]** 15 层逐条展开可能很长 → 同一时间只展开一个列和一个层。
- **[状态保持]** 切换设备后旧列/层可能不存在 → watch 重置 + 回退兜底。

## Migration Plan

1. 扩展页面类型与 mapper，生成 `columns/layers/magazines`。
2. 改造 `MagazinePanel` 为摘要卡。
3. 新增列/层 Tab 组件并接入 `DeviceResources`。
4. 新增 `MagazineSlotsDialog` 展示盘匣槽位与光盘动作。
5. 前端类型检查、ESLint、构建与页面冒烟。
6. 回滚：恢复旧平铺盘匣区域与映射。

## Open Questions

- 盘匣卡片是否需要展示槽位占用率条？默认展示占用/总数文本。
- 列/层 Tab 是否记忆上次选择？当前按设备重置到第一列/第一层。
