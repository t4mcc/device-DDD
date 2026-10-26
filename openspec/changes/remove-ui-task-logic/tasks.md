## 1. 后端请求契约

- [x] 1.1 `OpenMagazineTaskRequest`/`CloseMagazineTaskRequest` 增加可选 `column/layer/slot`，保留 `magazineId`
- [x] 1.2 `PickDiscTaskRequest` 增加可选 `column/layer/slot/discIndex`，保留 `discId`
- [x] 1.3 `MoveTaskRequest`/`BurnTaskRequest`/`ScanTaskRequest`/`MigrateTaskRequest` 增加可选源位置字段
- [x] 1.4 `PlaceDiscTaskRequest` 增加 `targetType`（DRIVE/SLOT）与可选目标位置，`discId` 改为可选
- [x] 1.5 `CreateTaskCommand` 增加源位置 `DiscPosition sourceLocation` 等字段，保持旧字段兼容

## 2. 后端解析与校验

- [x] 2.1 新增位置→资源解析器：`MagazineRepository.findByCoordinate` 解析 `magazineId`，`DiscRepository.findByPosition` 解析 `discId`
- [x] 2.2 解析器实现“显式 ID 优先、位置兜底”，位置不存在时抛出明确错误
- [x] 2.3 `CreateTaskUseCaseImpl` 接入解析器；`PLACE_DISC` 从 `device.getRobot().getCarryingDiscId()` 取携带盘片
- [x] 2.4 `CreateTaskUseCaseImpl` 校验设备已激活、盘匣/光盘/光驱存在及目标合法
- [x] 2.5 `TaskController` 透传新字段，确认失败时 `R.fail` 携带可读原因
- [x] 2.6 为解析与创建用例补单元测试：位置解析、显式 ID 优先、未激活、空盘位、无携带盘片

## 3. 刻录状态推送

- [x] 3.1 `DeviceEventMapper` 增加 `BURN_STARTED`/`BURN_COMPLETED`/`BURN_FAILED` 常量与映射（含 driveId/discId/taskId/error）
- [x] 3.2 确认 `HardwareFactPolicy` 的 BUSY/IDLE/FAULT 与刻录事件顺序一致
- [x] 3.3 补 `DeviceEventMapperTest` 覆盖三种刻录事件

## 4. UI 透传与去逻辑

- [x] 4.1 `three-drum/index.vue` 移除所有 `:disabled`（注册、激活、刷新、全部控制按钮）
- [x] 4.2 `useDrumAnimation.ts` 删除 `canRotate/canMoveArm/canPick/canDeliver/canMoveDisc/canBurn/canReturn`
- [x] 4.3 删除所有 `if (!canX()) return`、状态前置校验和 `loading` 早退；`loading` 只用于提示
- [x] 4.4 命令改为发送位置意图：开合盘匣/取盘/移盘/刻录/交盘/还盘均不再计算 `magazineId`/`discId`
- [x] 4.5 删除 `applyBurnAnimation` 的 4 秒定时器，改为消费 `BURN_*` 与 `DRIVE_STATUS_CHANGED`
- [x] 4.6 `resetAll` 只发送归位任务，状态由快照/事件校正
- [x] 4.7 更新 `api/interface/deviceControl.ts`、`api/modules/taskControl.ts` 的请求类型
- [x] 4.8 失败原因保持可见，控件失败后仍可继续点击

## 5. 验证

- [x] 5.1 后端编译通过：`.\mvnw.cmd -DskipTests compile`
- [x] 5.2 运行新增/相关后端单测
- [x] 5.3 UI 类型检查通过（改动文件 scoped 检查通过；仓库既有系统/用户/ProTable 类型错误未修复）
- [ ] 5.4 手工验证：未注册点击、运行中连续点击排队、空盘位取盘报错、刻录状态事件驱动、断线重连快照
- [x] 5.5 运行 `openspec validate remove-ui-task-logic`
