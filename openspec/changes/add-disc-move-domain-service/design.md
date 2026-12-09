## Context

原移盘顺序分散在应用层动作类中：`MoveProcessActions` 以及 BURN/SCAN/MIGRATE 的 actions 各自调用盘匣、机械手、光驱相关方法。领域层没有独立的移盘领域服务来表达“把一张盘从 A 搬到 B”的原子能力组合。本次变更后，MOVE 由 `MoveTaskHandler` 直接调用 `DiscMoveService`，`MoveProcessActions` 已删除；BURN/SCAN/MIGRATE 仍保持原 actions。

设备原子能力已经通过 `org.dxy.cases.port.out.DeviceExecution` 暴露：`openMagazine`、`pickDisc`、`closeMagazine`、`carryMove`、`ejectTray`、`placeDisc`、`retractTray` 等。领域服务可以依赖这个领域端口，组合出一次移盘，而不需要访问仓储、事件总线或事务。

## Goals / Non-Goals

**Goals:**

- 新增 `DiscMoveService` 接口（`org.dxy.domain.service`）与 `DiscMoveServiceImpl` 实现（`org.dxy.domain.service.impl`），接口只接收 `DiscMoveContext`：`move(DiscMoveContext)`。
- 移盘/还盘统一由 `move` 表达，由实现根据上下文规划并执行。
- 服务接收已加载聚合上下文，驱动聚合状态变化并收集领域事件。
- 返回结构化结果：成功/失败、已完成步骤、失败步骤、事件。
- 实现不访问 Repository、不保存聚合、不发布事件、不开启事务。

**Non-Goals:**

- 不改造 BURN/SCAN/MIGRATE 的 PM 和应用层 actions；它们仍在后续 change 接入。
- 不实现逆序补偿；失败即停止，物理现场由现有终态收敛/人工处理。
- 不改变 HTTP API、数据库、前端协议。
- 不在领域服务中维护 Process Manager 状态。

## Decisions

### 决策 1：领域服务只组合原子能力，不负责持久化

- `DiscMoveServiceImpl` 只依赖 `DeviceExecution` 端口；接口不暴露这些实现细节。
- 每个步骤先调用原子端口，成功后调用对应聚合方法；失败立即停止并做就地补偿。
- 服务只 `pullEvents()` 收集事件并返回，不调用 save/eventBus/事务。
- **理由**：领域层表达业务顺序，应用层负责持久化/发布，符合六边形边界。
- **备选**：把整段逻辑放回应用层。放弃，会继续分散且无法复用。

### 决策 2：密封上下文表达方向

- `DiscMoveContext` 是 sealed interface，只允许三种记录：
  - `SlotToDrive`：槽位 → 光驱
  - `SlotToSlot`：槽位 → 槽位
  - `DriveToSlot`：光驱 → 槽位
- 每种记录只包含该方向需要的聚合和位置，非法组合不可表达。
- `DiscMoveResult`：`success`、`completedSteps`、`failedStep`、`events`、`errorCode`、`message`。
- 执行器按方向分支；当前项目 Java 17 使用 `instanceof` 模式匹配，升级到 Java 21 后可改为穷尽 `switch`。
- **理由**：避免领域服务接收一堆可空散参数，方向字段类型精确，结果可测试。

### 决策 3：按密封方向直接执行

- `move` 接收已加载的 `DiscMoveContext`；实现按 `SlotToDrive` / `SlotToSlot` / `DriveToSlot` 直接执行固定步骤。
- 旋转在步骤执行时实时判断，不预生成 `ROTATE_TO_SOURCE`/`ROTATE_TO_TARGET`。
- 槽位移动使用目标盘匣；光驱移动使用 drive；还盘从光驱取盘并回到目标槽位。
- 失败时按已完成步骤就地补偿（关闭已打开盘匣、收回已弹出抽片），不引入 `MovePlan`/cursor。

### 决策 4：失败停止，不做 LIFO 补偿

- 任一步骤硬件失败或聚合操作抛异常，返回失败结果并保留已完成步骤/事件。
- 不执行反向关闭/回源；仅做就地收尾（关闭已打开盘匣、收回已弹出抽片），不回送光盘。
- **理由**：当前系统已移除逆序补偿，领域服务不应重新引入。

## Risks / Trade-offs

- **[领域服务直接调用硬件端口]** → 端口属于领域层，适配器在基础设施层；领域服务仍不依赖具体 PLC。
- **[聚合事件被 pull 走]** → 调用方必须发布返回的事件；`MoveTaskHandler` 负责发布并更新任务终态。
- **[MOVE 不再有 process_instance]** → MOVE 直接执行，不参与 `ProcessRecovery`/`ProcessWatchdog`；失败由 `TaskTerminationPolicy` 收敛。
- **[失败现场不恢复]** → 与现有策略一致，由告警/人工处理。

## Migration Plan

1. 新增 `DiscMoveService` / `DiscMoveContext` / `DiscMoveResult`。
2. 实现 `DiscMoveServiceImpl.move`，按密封方向直接执行步骤并实时判断旋转。
3. 新增领域服务单元测试（成功、失败、事件、步骤顺序）。
4. 更新 `AGENTS.md` 和领域模型图。
5. 回滚：删除新增类/测试/文档；无数据库或 API 影响。

## Open Questions

- BURN/SCAN/MIGRATE 的 actions 是否全部改为调用该服务？当前不在本次范围。
- 失败结果是否需要包含已产生的部分事件？当前包含，由调用方决定是否发布。
