## Why

当前设备页是一个单页深色控制台，把设备切换、设备信息、盘匣/光驱/机械手和手动动作混在同一块区域，层级不清、复用组件少，且部分字段仍绑定已退役的 `deviceCode`、`discNo`、`discType`、`writable` 等旧模型。`vale-ui` 的设备页已经用“设备页签 → 概览 → 统计 → 资源分区 → 详情抽屉”的结构验证过，本项目可以直接参考它的信息架构，同时保留现有后端查询与任务接口。

## What Changes

- **BREAKING（前端页面结构）**：重做 `views/device/index.vue`，采用 Vale 设备页的组织方式：
  - 页面头部：刷新、同步、添加设备
  - 设备页签：按设备摘要切换
  - 设备概览：ID、型号、IP/端口、激活状态、运行状态、转筒拓扑
  - 统计卡：盘匣数、槽位总数/占用/空闲、光盘数、光驱数、机械手状态
  - 资源分区：盘匣与槽位、光驱、机械手、光盘
  - 详情抽屉：选中盘匣/光盘/光驱/机械手后展示详情与可用动作
  - 添加设备弹窗
- 新增页面局部类型与映射层，把现有 `DeviceVO`、`MagazineVO`、`DriveVO`、`RobotVO`、`DiscVO` 映射为页面展示模型。
- 复用现有设备查询、手动控制和任务接口，不新增后端接口。
- 盘匣槽位占用从 `MagazineVO.slots` 的 `槽位:光盘ID` 投影解析，不引入新的槽位表。
- 光盘按当前 `DiscVO`（含盘面 `sides`）展示容量、状态与位置，不再使用旧的 `discNo/discType/writable`。
- 资源动作（开/关盘匣、转筒、抽片、机械手移动/归位/取放、清障、刻录/扫描/回迁/清理）放到详情抽屉或概览操作区。
- 保留现有 3D 转筒页面路由；本次只重做设备管理页，不替换 3D 视图。
- 样式改为复用 Vale 页的主题变量与卡片/面板结构，移除当前硬编码深色页面风格。

## Capabilities

### New Capabilities

- `device-page-redesign`: 设备管理页的页签、概览、统计、资源分区、详情抽屉、设备操作与现有数据映射。

### Modified Capabilities

<!-- openspec/specs/ 当前没有已归档的设备页规格；本变更新增页面能力。 -->

## Impact

- `device-job-ui`：
  - 重写 `views/device/index.vue`
  - 新增 `views/device/types.ts`、`mapper.ts`、必要组件（设备页签、概览、统计卡、资源分区、详情抽屉、添加设备弹窗）
  - 复用 `api/modules/deviceControl.ts`、`taskControl.ts`
- 后端：无接口、数据库或领域模型变更。
- 测试：前端类型检查、资源映射单元测试、页面冒烟；不新增后端测试。
