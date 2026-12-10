## Context

当前 `MagazineSlotsDialog.vue`：

- 每个槽位是单选按钮，选中槽位后显示该光盘详情；
- 动作只有拉开/关闭盘匣、刻录、扫描、回迁；
- 刻录/扫描/回迁只传 `discId`，而 BURN/SCAN/MIGRATE 的创建校验要求目标光驱，实际会失败；
- 没有盘面多选，也没有规格确认、初始化、启用/禁用盘面。

vale 的盘匣弹窗：

- 槽位与盘面都可多选，头部显示“已选 N 抽片 · M 盘面”；
- 动作包含规格确认、初始化、扫描、禁用/启用盘面；
- 规格确认支持“整个盘匣”或“已选槽位范围”；
- 扫描按选中盘面执行（vale 有翻盘器）。

device-job 没有翻盘器，扫描只能扫描当前朝上盘面；因此“扫描”按光盘创建任务，盘面选择用于规格确认和启用/禁用。

## Goals / Non-Goals

**Goals:**

- 槽位与盘面多选，头部显示选中数量。
- 增加规格确认、初始化、扫描、启用盘面、禁用盘面。
- 修复刻录/扫描/回迁缺少目标光驱的问题。
- 批量动作给出成功/失败数量，不整体回滚。
- 初始化作为正式任务类型接入现有任务管线。

**Non-Goals:**

- 不实现翻盘器、盘面翻转、按盘面翻盘扫描。
- 不实现整个盘匣的批量初始化；初始化只针对选中槽位。
- 不实现跨设备批量操作。
- 不引入新的任务队列模型；每张光盘/每个槽位各创建一个任务。

## Decisions

### 1. 选择模型

`MagazineSlotsDialog` 维护：

```ts
selectedSlots = ref<Set<number>>(new Set());   // 槽位号
selectedSides = ref<Set<number>>(new Set());   // 盘面 ID
```

- 点击槽位卡片切换槽位选中；点击盘面复选框切换盘面选中。
- 槽位卡片上的复选框与卡片点击等价。
- 头部显示：`已选 {{ selectedSlots.size }} 槽位 · {{ selectedSides.size }} 盘面`。
- 切换盘匣、关闭弹窗时清空选择。
- 详情区显示最后点击的槽位光盘，不参与批量动作。

### 2. 动作与目标映射

| 动作 | 目标 | 调用 |
|---|---|---|
| 规格确认 | 选中槽位内的光盘；未选槽位时整个盘匣 | `POST /api/devices/discs/confirm-media` |
| 初始化 | 每个选中槽位 | `POST /api/tasks/magazines/slots/initialize`（每槽一次） |
| 扫描 | 选中槽位内的光盘 | `POST /api/tasks/scan`（每盘一次） |
| 启用/禁用盘面 | 选中盘面 ID | `POST /api/disc-sides/enabled` |
| 刻录 | 选中槽位内的光盘 | `POST /api/tasks/burn`（每盘一次） |
| 回迁 | 选中槽位内的光盘 | `POST /api/tasks/migrate`（每盘一次） |
| 拉开/关闭盘匣 | 当前盘匣 | 现有任务接口 |

- 规格确认未选择槽位时，目标为当前盘匣内全部有盘槽位。
- 初始化、扫描、刻录、回迁、盘面操作未选择目标时按钮禁用或提示。
- 扫描/刻录/回迁需要目标光驱：从 `device.drives` 中取第一个 `status === "IDLE"` 的光驱；没有则提示“没有空闲光驱”，不下发。
- 多张光盘使用同一空闲光驱创建任务，由调度器按设备串行执行。

### 3. 规格确认子弹窗

新增 `DiscSpecConfirmDialog.vue`：

- 型号下拉：来自 `GET /api/discs/models`；
- 盘面：A / B（默认当前朝上盘面）；
- 介质状态：`UNUSED`、`FULL`、`CLOSED`、`ABNORMAL`（不提供 `WRITING`）；
- 提交 `discIds + model + side + status`，成功后清空已选槽位并刷新弹窗槽位。

后端新增型号目录接口：

```java
record DiscModelVO(String model, long capacityPerSide, long usableCapacityPerSide, int sideCount)
```

`GET /api/discs/models` 返回 `DiscModel.values()`。

### 4. 盘面启用/禁用

新增：

```java
record SetDiscSidesEnabledCommand(List<DiscSideId> sideIds, boolean enabled)
interface SetDiscSidesEnabledUseCase { void execute(SetDiscSidesEnabledCommand command); }
```

- 实现：去重、批量加载盘面、逐个 `disable()/enable()`、批量更新。
- 盘面不存在时返回可读错误；已是目标状态时保持幂等。
- 控制器：`POST /api/disc-sides/enabled`，请求 `{sideIds, enabled}`。

### 5. 初始化任务

新增任务类型 `INITIALIZE_SLOT`，按现有任务管线完整接线：

- `InitializeSlotSpec(MagazineId magazineId, int slotIndex)`；
- `TaskType.INITIALIZE_SLOT`，加入 `TaskSpec` permits；
- `TaskFactory.createInitializeSlot` + `InitializeSlotTaskCreatedEvent`；
- `InitializeSlotTaskCreationStrategy`；
- `DeviceActionTaskHandler` 增加分支：调用 `DeviceExecution.initializeSlot(magazineId, slotIndex)`；
- `DeviceExecution.initializeSlot`、`DeviceOperator.initializeSlot`、`DefaultDeviceOperator` 桩实现、`DeviceExecutionImpl` 委托；
- `TaskResourceResolver` 校验盘匣存在、槽位在设备拓扑范围内；
- `TaskDeviceResolver` 用盘匣所属设备解析；
- `TaskScheduler` 订阅 `InitializeSlotTaskCreatedEvent`；
- `TaskSpecCodec` 编解码 `magazineId + slotIndex`；
- 控制器 `POST /api/tasks/magazines/slots/initialize`，请求 `{deviceId?, magazineId, slotIndex}`。

- 一个槽位一个任务；多个槽位由前端循环创建。
- 当前设备端口是桩实现，初始化命令返回成功；接真实 PLC 时替换。

### 6. 扫描语义

- 选择盘面不改变扫描任务数量；扫描任务按光盘创建，扫描当前 `faceUpSide`。
- 若需要扫描另一面，需要先翻盘/移盘；device-job 当前不做。
- 规格确认的盘面选择决定 `side` 字段；启用/禁用盘面的盘面选择直接作用于对应 `DiscSide`。

### 7. 批量结果反馈

- 每个动作收集每个任务的 Promise 结果：
  - 全部成功：`ElMessage.success("已创建 N 个任务")`；
  - 部分失败：`ElMessage.warning("成功 X 个，失败 Y 个")`，失败项保留选中；
  - 全部失败：`ElMessage.error`。
- 规格确认与盘面启用/禁用是单次批量接口，按接口结果提示。
- 执行中禁用动作按钮，避免重复提交。

### 8. 选择状态重置

- 切换盘匣、关闭弹窗：清空槽位与盘面选择。
- 槽位数据重新加载后：移除已不存在的槽位/盘面选择。
- 任务创建成功后刷新设备详情；弹窗按当前盘匣重新加载槽位。

## Risks / Trade-offs

- **[初始化是桩命令]** 设备端口尚无真实初始化语义 → 当前返回成功；接硬件时需补 PLC 命令。
- **[扫描按盘不按面]** 与 vale 有差距 → 无翻盘器，按盘面扫描不可实现；盘面选择只用于规格确认与禁用。
- **[同一光驱并发]** 多张盘使用同一空闲光驱 → 任务会串行，若期间光驱被占用，后续任务创建可能失败；按失败数量提示。
- **[批量部分失败]** 不整体回滚 → 已创建任务继续执行，失败项保留选中供重试。
- **[初始化任务量]** 每个槽位一个任务 → 一次选很多槽位会产生较多任务；由设备串行调度。
- **[规格确认状态选择]** 只提供 UNUSED/FULL/CLOSED/ABNORMAL → 避免人工把盘面设为 WRITING。

## Migration Plan

1. 后端：盘面启用/禁用用例与接口、型号目录接口。
2. 后端：初始化任务类型与设备端口桩。
3. 前端：API 与规格确认弹窗。
4. 前端：`MagazineSlotsDialog` 多选与动作区。
5. 后端 `clean compile`；前端 `type:check`、ESLint、构建；弹窗手工检查。
6. 回滚：恢复单选弹窗与旧动作区；新增接口与任务类型保留但不调用。

## Open Questions

- 初始化是否需要“整个盘匣”批量入口？当前只做选中槽位。
- 扫描是否需要在弹窗内让用户显式选择目标光驱？当前自动取第一个空闲光驱。
