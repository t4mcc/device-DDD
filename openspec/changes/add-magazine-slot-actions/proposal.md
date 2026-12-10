## Why

盘匣槽位弹窗目前只有“单个槽位选中 + 拉开/关闭盘匣 + 刻录/扫描/回迁”，缺少 vale 弹窗里的批量操作：多选槽位与盘面、规格确认、初始化、按盘面扫描、启用/禁用盘面。现有刻录/扫描/回迁按钮只传光盘 ID，而 device-job 的 BURN/SCAN/MIGRATE 任务必须带目标光驱，实际创建会失败。

## What Changes

- 槽位弹窗改为**多选**：
  - 每个槽位可勾选；
  - 每个盘面（A/B）可勾选；
  - 头部显示“已选 N 槽位 · M 盘面”。
- 头部动作区对齐 vale：
  - **规格确认**：对选中槽位内的光盘（未选槽位时默认整个盘匣）批量确认型号、盘面与介质状态。
  - **初始化**：对选中槽位创建初始化任务。
  - **扫描**：对选中槽位内的光盘创建扫描任务。
  - **启用盘面 / 禁用盘面**：对选中盘面批量设置禁用状态。
  - **刻录 / 回迁**：对选中槽位内的光盘创建任务。
  - **拉开盘匣 / 关闭盘匣**：保留。
- 刻录/扫描/回迁补齐目标光驱：前端从当前设备中选择空闲光驱；没有空闲光驱时提示并不能下发。
- 规格确认复用现有 `POST /api/devices/discs/confirm-media`，新增型号目录查询接口供选择型号。
- 盘面启用/禁用新增用例与接口，调用 `DiscSide.disable()/enable()`。
- 初始化新增任务类型 `INITIALIZE_SLOT`，按“任务类型 → 规格 → 工厂 → 创建策略 → 执行器 → 调度事件 → 控制器”完整接线；设备端口新增初始化槽位命令（当前桩实现返回成功）。
- 扫描按“每张光盘一次”创建任务，扫描当前朝上盘面；device-job 没有翻盘器，不实现 vale 的按盘面翻盘扫描。
- 批量动作逐项创建任务/调用接口；部分失败时汇总成功与失败数量，不整体回滚。

## Capabilities

### New Capabilities

- `magazine-slot-batch-actions`: 盘匣槽位的多选、批量规格确认、初始化、扫描、盘面启用/禁用与任务下发。

### Modified Capabilities

<!-- openspec/specs/ 没有已归档的槽位操作主规格；本变更新增该能力。 -->

## Impact

- `device-job-ui`：
  - `MagazineSlotsDialog.vue` 多选与动作区
  - 新增规格确认子弹窗
  - `api/interface/deviceControl.ts`、`api/modules/deviceControl.ts`、`api/modules/taskControl.ts`
- `device-job-domain`：`TaskType`、`TaskSpec`、`InitializeSlotSpec`、`TaskFactory`、`DiscSide`/盘面命令、`DeviceExecution`。
- `device-job-case`：初始化创建策略/执行绑定、`TaskResourceResolver`、`TaskDeviceResolver`、盘面启用禁用用例。
- `device-job-type`：初始化任务请求、盘面启用禁用请求、型号 VO。
- `device-job-trigger`：初始化任务接口、盘面启用禁用接口、型号目录接口、调度事件订阅。
- `device-job-infrastructure`：`TaskSpecCodec`、`DefaultDeviceOperator`、`DeviceExecutionImpl`。
- 验证：后端 `clean compile`、接口冒烟、前端 `type:check`/ESLint/构建、弹窗手工检查。
