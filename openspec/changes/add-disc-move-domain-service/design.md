## Context

当前移盘顺序分散在应用层动作类中：`MoveProcessActions` 以及 BURN/SCAN/MIGRATE 的 actions 各自调用盘匣、机械手、光驱相关方法。领域层已有 `DiscMoveService` 负责规划 `MovePlan`，但没有一个领域服务真正表达“把一张盘从 A 搬到 B”的原子能力组合。

设备原子能力已经通过 `org.dxy.domain.port.DeviceExecution` 暴露：`openMagazine`、`pickDisc`、`closeMagazine`、`carryMove`、`ejectTray`、`placeDisc`、`retractTray` 等。领域服务可以依赖这个领域端口，组合出一次移盘，而不需要访问仓储、事件总线或事务。

## Goals / Non-Goals

**Goals:**

- 新增 `DiscMoveService` 接口（`org.dxy.domain.service`）与 `DiscMoveServiceImpl` 实现（`org.dxy.domain.service.impl`），接口只表达业务意图：`move(DiscId, DiscLocation, DiscLocation)`。
- 移盘/还盘统一由 `move` 表达，由实现内部解析聚合、规划和执行。
- 服务接收业务意图，驱动聚合状态变化并收集领域事件。
- 返回结构化结果：成功/失败、已完成步骤、失败步骤、事件。
- 实现只读仓储，不保存聚合、不发布事件、不开启事务。

**Non-Goals:**

- 本次不改造现有 PM 和应用层 actions；后续再接入。
- 不实现逆序补偿；失败即停止，物理现场由现有终态收敛/人工处理。
- 不改变 HTTP API、数据库、前端协议。
- 不在领域服务中维护 Process Manager 状态。

## Decisions

### 决策 1：领域服务只组合原子能力，不负责持久化

- `DiscMoveServiceImpl` 依赖 `DiscMovePlanner`、仓储端口和 `DeviceExecution` 端口；接口不暴露这些实现细节。
- 每个步骤先调用原子端口，成功后调用对应聚合方法；失败立即停止。
- 服务只 `pullEvents()` 收集事件并返回，不调用 save/eventBus/事务。
- **理由**：领域层表达业务顺序，应用层负责持久化/发布，符合六边形边界。
- **备选**：把整段逻辑放回应用层。放弃，会继续分散且无法复用。

### 决策 2：上下文与结果使用显式类型

- `DiscMoveContext`：`taskId`、`device`、`sourceMagazine`、`targetMagazine`、`drive`、`disc`、`sourcePosition`、`targetPosition`。
- `DiscMoveResult`：`success`、`completedSteps`、`failedStep`、`events`、`errorCode`、`message`。
- **理由**：避免领域服务接收一堆散参数，结果可测试、可诊断。

### 决策 3：按 `MovePlan` 执行，不重复规划

- `move` 接收业务意图 `discId` / `from` / `to`；实现内部调用 `DiscMovePlanner` 生成 `MovePlan`。
- 服务按 `MoveStep` 顺序执行；对 `ROTATE_TO_SOURCE`/`ROTATE_TO_TARGET` 按需执行。
- 槽位移动使用目标盘匣；光驱移动使用 drive；还盘从光驱取盘并回到目标槽位。
- **理由**：规划与执行分离，避免服务内重新推导前置条件。

### 决策 4：失败停止，不做补偿

- 任一步骤硬件失败或聚合操作抛异常，返回失败结果并保留已完成步骤/事件。
- 不执行反向关闭/回源；由调用方按现有终态收敛策略处理。
- **理由**：当前系统已移除逆序补偿，领域服务不应重新引入。

## Risks / Trade-offs

- **[领域服务直接调用硬件端口]** → 端口属于领域层，适配器在基础设施层；领域服务仍不依赖具体 PLC。
- **[聚合事件被 pull 走]** → 调用方必须发布返回的事件；后续接入时要明确约定。
- **[未接入应用层]** → 本次只新增能力，实际流程仍走旧 actions；需要在后续 change 切换。
- **[失败现场不恢复]** → 与现有策略一致，由告警/人工处理。

## Migration Plan

1. 新增 `DiscMoveService` / `DiscMoveContext` / `DiscMoveResult`。
2. 实现 `DiscMoveServiceImpl.move`，内部调用 `DiscMovePlanner` 并执行步骤。
3. 新增领域服务单元测试（成功、失败、事件、步骤顺序）。
4. 更新 `AGENTS.md` 和领域模型图。
5. 回滚：删除新增类/测试/文档；无数据库或 API 影响。

## Open Questions

- 后续是否让 `MoveProcessActions` / BURN/SCAN/MIGRATE actions 全部改为调用该服务？当前不在本次范围。
- 失败结果是否需要包含已产生的部分事件？当前包含，由调用方决定是否发布。
