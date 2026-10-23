## 1. 领域契约

- [x] 1.1 新增密封 `DiscMoveContext`：`SlotToDrive` / `SlotToSlot` / `DriveToSlot` 三种方向记录
- [x] 1.2 新增 `DiscMoveResult`：success、completedSteps、failedStep、events、errorCode、message
- [x] 1.3 定义接口 `DiscMoveService`：只接收应用层已加载的 `DiscMoveContext`，方法为 `move(DiscMoveContext)`

## 2. 领域服务

- [x] 2.1 新增 `DiscMoveService` 接口（`org.dxy.domain.service`）与 `DiscMoveServiceImpl` 实现（`org.dxy.domain.service.impl`），实现只依赖上下文和 `DeviceExecution`
- [x] 2.2 按密封方向直接执行固定步骤，不引入 `MovePlan`/cursor/规划器
- [x] 2.3 实现源侧步骤：转筒、开盘匣、取盘、关盘匣
- [x] 2.4 实现光驱侧步骤：弹片、从光驱取盘、收片、放盘
- [x] 2.5 实现槽位侧步骤：转筒、开盘匣、放盘、关盘匣
- [x] 2.6 每步成功后更新聚合并记录 `completedSteps`
- [x] 2.7 失败时停止后续步骤并就地补偿，返回 `failedStep` 和错误信息
- [x] 2.8 通过 `pullEvents()` 收集事件并放入 `DiscMoveResult`

## 3. 测试

- [x] 3.1 新增 `DiscMoveServiceImplTest`：移盘成功，校验原子能力顺序
- [x] 3.2 新增槽位移动成功，校验目标盘匣步骤
- [x] 3.3 覆盖按需转筒：已对准时不调用 `rotateDrum`
- [x] 3.4 覆盖失败：任一步骤失败后不再调用后续原子能力
- [x] 3.5 校验失败前已完成步骤和事件保留
- [x] 3.6 校验光驱 → 槽位还盘从光驱取盘并放回目标槽位

## 4. MOVE 应用层接入

- [x] 4.1 新增 `MoveTaskHandler`：加载 Task/Disc/Device/Magazine/Drive，构造 `SlotToDrive` 并调用 `DiscMoveService.move`
- [x] 4.2 `TaskDispatcher` 的 MOVE 分支直接调用 `MoveTaskHandler`，不再启动 `MoveProcessManager`
- [x] 4.3 删除 `MoveProcessManager` / `MoveProcessDefinition` / `MoveProcessActions` / MOVE 状态与动作枚举
- [x] 4.4 成功时完成任务并释放设备锁；失败时交给 `TaskTerminationPolicy`
- [x] 4.5 新增 `MoveTaskHandlerTest` 覆盖成功/失败终态，更新路由与 transfer 测试
- [x] 4.6 在 `device-job-app` 注册 `DiscMoveServiceImpl` 为 `DiscMoveService` Bean

## 5. 文档与验证

- [x] 5.1 更新 `AGENTS.md`：MOVE 直连领域服务、仅 BURN/SCAN/MIGRATE 使用 PM
- [x] 5.2 更新 `docs/应用边界图.puml` / `docs/领域模型图.puml`：移除 `MoveProcessManager`，标注 `MoveTaskHandler`
- [x] 5.3 运行 `.\mvnw.cmd -pl device-job-domain -am test`，确认领域测试通过
- [x] 5.4 运行 `.\mvnw.cmd -pl device-job-app -am clean test`，确认全量测试通过
