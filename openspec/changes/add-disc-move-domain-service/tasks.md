## 1. 领域契约

- [x] 1.1 新增 `DiscMoveContext`：taskId、device、sourceMagazine、targetMagazine、drive、disc、sourcePosition、targetPosition
- [x] 1.2 新增 `DiscMoveResult`：success、completedSteps、failedStep、events、errorCode、message
- [x] 1.3 定义接口 `DiscMoveService`：只表达业务意图 `move(DiscId, DiscLocation, DiscLocation)`

## 2. 领域服务

- [x] 2.1 新增 `DiscMoveService` 接口（`org.dxy.domain.service`）与 `DiscMoveServiceImpl` 实现（`org.dxy.domain.service.impl`），实现内部使用规划器和只读仓储
- [x] 2.2 实现按 `MoveStep` 顺序执行的主流程
- [x] 2.3 实现源侧步骤：转筒、开盘匣、取盘、关盘匣
- [x] 2.4 实现光驱侧步骤：弹片、从光驱取盘、收片、放盘
- [x] 2.5 实现槽位侧步骤：转筒、开盘匣、放盘、关盘匣
- [x] 2.6 每步成功后更新聚合并记录 `completedSteps`
- [x] 2.7 失败时停止后续步骤，返回 `failedStep` 和错误信息，不补偿
- [x] 2.8 通过 `pullEvents()` 收集事件并放入 `DiscMoveResult`

## 3. 测试

- [x] 3.1 新增 `DiscMoveServiceImplTest`：移盘成功，校验原子能力顺序
- [x] 3.2 新增槽位移动成功，校验目标盘匣步骤
- [x] 3.3 覆盖按需转筒：已对准时不调用 `rotateDrum`
- [x] 3.4 覆盖失败：任一步骤失败后不再调用后续原子能力
- [x] 3.5 校验失败前已完成步骤和事件保留
- [x] 3.6 校验光驱 → 槽位还盘从光驱取盘并放回目标槽位

## 4. 文档与验证

- [x] 4.1 更新 `AGENTS.md`：增加移盘领域服务说明
- [x] 4.2 更新 `docs/领域模型图.puml`：增加 `DiscMoveService` 与 `MovePlan` 关系
- [x] 4.3 运行 `.\mvnw.cmd -pl device-job-domain -am test`，确认领域测试通过
- [x] 4.4 运行 `.\mvnw.cmd -pl device-job-app -am clean test`，确认全量测试通过
