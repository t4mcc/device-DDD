## Context

当前设备页 `views/device/index.vue` 是一个大而全的深色页面：

- 设备切换、设备信息、手动动作、盘匣/光驱/机械手/光盘混在一起。
- 使用旧的 `deviceCode`、`discNo`、`discType`、`writable` 等字段，与当前后端 VO 不一致。
- 缺少设备概览、统一统计和资源详情抽屉。
- 样式硬编码深色变量，与项目其他页面的主题体系脱节。

`vale-ui` 的设备页已经把“设备页签 → 概览 → 统计卡 → 资源分区 → 详情抽屉”拆得很清楚。本次参考它的结构与视觉语言，用本项目现有 API 重做设备管理页，不改后端。

## Goals / Non-Goals

**Goals:**

- 用设备摘要页签切换设备，按 ID 懒加载详情并缓存。
- 提供设备概览、统计卡、资源分区和详情抽屉。
- 全部数据来自现有 `DeviceVO`、`MagazineVO`、`DriveVO`、`RobotVO`、`DiscVO`。
- 盘匣槽位占用从 `MagazineVO.slots` 解析，不新增槽位接口。
- 保留现有手动控制与任务创建能力，并整理到概览操作区/详情抽屉。
- 采用主题变量与组件拆分，移除单文件大页面。

**Non-Goals:**

- 不新增或修改后端接口、数据库和领域模型。
- 不替换现有 3D 转筒页面路由。
- 不实现新的设备协议或任务类型。
- 不做设备初始化/翻盘器等当前后端不存在的能力。
- 不改变已有任务创建、控制接口的语义。

## Decisions

### 1. 页面信息架构对齐 Vale

```text
页面头部（刷新 / 同步配置 / 添加设备）
设备页签
设备概览（身份、连接、激活、转筒拓扑）
统计卡（盘匣、槽位、光盘、光驱、机械手）
资源分区（盘匣与槽位 / 光驱 / 机械手 / 光盘）
资源详情抽屉
```

**理由：** Vale 页面已经用这套结构区分“设备级信息”和“资源级操作”，比当前单页堆叠更易扫描。

### 2. 页面局部类型与映射层

新增：

- `views/device/types.ts`：页面展示模型（设备、盘匣、槽位、光驱、机械手、光盘、选中资源）。
- `views/device/mapper.ts`：把后端 VO 映射为页面模型。

映射规则：

- 设备：`DeviceVO` → 设备概览 + 转筒拓扑 + 激活状态。
- 盘匣：`MagazineVO.slots` 的 `槽位:光盘ID` 解析为槽位占用；`openState` 映射开合。
- 光驱：`DriveVO.status/currentDiscId/trayState`。
- 机械手：`RobotVO.status/carryingDiscId/zPosition`。
- 光盘：`DiscVO` 的 `sides` 展示盘面容量/状态；`currentLocation` 展示位置。

**备选方案：** 在模板里直接操作后端 VO。放弃：页面会再次散落字段解析，难以维护。

### 3. 设备页签与详情缓存

- 设备列表用 `queryDevicesApi`。
- 当前设备详情用 `queryDeviceDetailApi`，按设备 ID 缓存到 `details` Map；切换页签时命中缓存直接渲染，否则懒加载。
- 刷新按钮清空当前设备缓存并重新加载详情。

### 4. 资源分区适配本项目模型

Vale 的抽屉/盘匣/抽片/翻盘器结构对应到本项目：

- **盘匣与槽位**：按转筒列/层分组，显示盘匣开合、槽位占用、光盘卡片。
- **光驱**：卡片展示状态、当前盘、托盘状态。
- **机械手**：卡片展示状态、携带盘、最近目标/位置。
- **光盘**：列表/网格展示编码、型号、当前盘面、容量与位置。

不展示 Vale 中本项目不存在的翻盘器/独立机械臂列表。

### 5. 详情抽屉承载资源动作

选中盘匣/光盘/光驱/机械手后打开抽屉：

- 盘匣：开/关盘匣。
- 光驱：弹出/收回托盘、清除故障、还盘。
- 机械手：移动、归位、取盘、放盘、清除故障。
- 光盘：查看盘面容量/状态、刻录/扫描/回迁/清理入口。
- 设备概览保留刻录/回迁/清理等全局动作。

动作仍调用现有 `deviceControl.ts` / `taskControl.ts`，成功后刷新当前设备。

### 6. 组件拆分

新增页面组件：

```text
components/DeviceHeader.vue
components/DeviceTabs.vue
components/DeviceOverview.vue
components/DeviceStats.vue
components/DeviceResources.vue
components/MagazinePanel.vue
components/DriveCard.vue
components/RobotCard.vue
components/DiscCard.vue
components/ResourceDrawer.vue
components/AddDeviceDialog.vue
```

`index.vue` 只负责加载状态、选中设备、选中资源和动作分发。

### 7. 样式与主题

- 使用 Vale 页的主题变量思路（`--next-bg-main-color`、面板/线条/文字/强调色变量），不再硬编码整页深色。
- 卡片、分区标题、统计卡、抽屉共用页面级 CSS 变量。
- 保留少量深色面板作为资源卡视觉，但由页面变量控制。

### 8. 保留 3D 视图

`views/device/three-drum/index.vue` 继续作为独立页面；设备管理页可提供“3D 视图”入口，不把 3D 场景嵌入新页面。

## Risks / Trade-offs

- **[前端大改]** 现有页面样式和组件可能被其他路由引用 → 先确认引用，仅重写管理页；保留 3D 页面与旧 API 模块。
- **[数据字段缺失]** 后端没有 Vale 的抽屉/翻盘器/槽位独立 VO → 按本项目模型裁剪，不伪造字段。
- **[槽位解析错误]** `slots` 是 `槽位:盘片ID` 逗号串 → 映射层集中解析并处理空值/异常。
- **[操作后状态不同步]** 手动动作成功后只刷新当前设备详情 → 统一动作完成后调用 `reloadDevice(activeId)`。
- **[主题不统一]** 页面可能仍偏深色 → 用主题变量，先在浅色/深色下检查对比度。

## Migration Plan

1. 新增页面类型与 mapper。
2. 新增页签、概览、统计、资源、抽屉、添加设备组件。
3. 重写 `views/device/index.vue` 为组合页面。
4. 迁移现有手动控制和任务动作到概览/抽屉。
5. 删除旧页面的死字段与不再使用的局部组件引用。
6. 前端类型检查、构建与页面冒烟。
7. 回滚：恢复旧 `index.vue` 与组件文件，新增组件不参与路由即可。

## Open Questions

- 设备页是否保留“同步配置”按钮？当前后端有同步接口，默认保留。
- 盘匣按“列/层”分组还是按盘匣序号平铺？默认按列/层分组，便于对应转筒结构。
- 光盘列表是否默认折叠？当前放在资源分区内，可折叠。
