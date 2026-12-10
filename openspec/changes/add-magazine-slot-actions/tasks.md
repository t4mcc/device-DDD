## 1. 前端接口

- [x] 1.1 `api/interface/deviceControl.ts` 增加 `DiscModelVO`、`SetDiscSidesEnabledParams`、`InitializeSlotTaskParams`
- [x] 1.2 `api/modules/deviceControl.ts` 增加型号目录、规格确认、盘面启用/禁用接口
- [x] 1.3 `api/modules/taskControl.ts` 增加初始化槽位任务接口
- [x] 1.4 规格确认接口复用 `POST /api/devices/discs/confirm-media`

## 2. 槽位弹窗

- [x] 2.1 `MagazineSlotsDialog.vue` 增加 `selectedSlots`、`selectedSides` 多选状态
- [x] 2.2 槽位卡片与盘面增加复选框，头部显示“已选 N 槽位 · M 盘面”
- [x] 2.3 新增 `DiscSpecConfirmDialog.vue`：型号、盘面、介质状态
- [x] 2.4 动作区增加规格确认、初始化、扫描、启用盘面、禁用盘面
- [x] 2.5 规格确认目标：选中槽位光盘；未选槽位时整个盘匣
- [x] 2.6 初始化按选中槽位逐个创建任务
- [x] 2.7 扫描/刻录/回迁按选中槽位光盘逐个创建任务，使用第一个空闲光驱
- [x] 2.8 盘面启用/禁用调用批量接口
- [x] 2.9 批量结果汇总成功/失败数量，失败项保留选中
- [x] 2.10 切换盘匣/关闭弹窗/刷新后清理无效选择
- [x] 2.11 动作执行中禁用按钮，空目标时提示

## 3. 盘面启用/禁用

- [x] 3.1 新增 `SetDiscSidesEnabledCommand` 与 `SetDiscSidesEnabledUseCase`
- [x] 3.2 实现批量加载盘面、`disable()/enable()`、批量更新
- [x] 3.3 新增请求 DTO 与 `DiscSideController`：`POST /api/disc-sides/enabled`
- [x] 3.4 校验盘面存在、去重、幂等

## 4. 型号目录

- [x] 4.1 新增 `DiscModelVO`
- [x] 4.2 新增 `GET /api/discs/models`，返回 `DiscModel.values()`
- [x] 4.3 前端规格确认弹窗加载型号目录

## 5. 初始化任务

- [x] 5.1 `TaskType` 增加 `INITIALIZE_SLOT`
- [x] 5.2 新增 `InitializeSlotSpec(magazineId, slotIndex)` 并加入 `TaskSpec` permits
- [x] 5.3 `TaskFactory.createInitializeSlot` 与 `InitializeSlotTaskCreatedEvent`
- [x] 5.4 新增初始化任务创建策略、执行器绑定
- [x] 5.5 `DeviceActionTaskHandler` 增加初始化槽位分支
- [x] 5.6 `DeviceExecution`、`DeviceOperator`、`DefaultDeviceOperator`、`DeviceExecutionImpl` 增加初始化槽位命令
- [x] 5.7 `TaskResourceResolver` 校验盘匣与槽位范围
- [x] 5.8 `TaskDeviceResolver` 解析初始化任务的设备
- [x] 5.9 `TaskScheduler` 订阅初始化任务创建事件
- [x] 5.10 `TaskSpecCodec` 编解码初始化规格
- [x] 5.11 新增请求 DTO 与 `POST /api/tasks/magazines/slots/initialize`

## 6. 验证

- [x] 6.1 后端 `./mvnw.cmd -pl device-job-app -am -DskipTests clean compile` 通过
- [x] 6.2 前端 `pnpm run type:check`：变更文件无类型错误
- [x] 6.3 变更文件 ESLint 通过
- [x] 6.4 Vite 构建通过
- [x] 6.5 页面手工检查：多选、计数、动作按钮启用/禁用状态已验证（新接口需重启后端后冒烟）
- [ ] 6.6 接口冒烟：型号目录、盘面启用/禁用、初始化任务、规格确认（需重启后端）
- [x] 6.7 运行 `openspec.cmd validate add-magazine-slot-actions --strict`
