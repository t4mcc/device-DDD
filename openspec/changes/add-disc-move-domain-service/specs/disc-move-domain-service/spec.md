## ADDED Requirements

### Requirement: 领域层提供移盘服务接口与实现

系统 SHALL 在 `org.dxy.domain.service` 提供 `DiscMoveService` 接口，并在 `org.dxy.domain.service.impl` 提供 `DiscMoveServiceImpl` 实现；接口接收应用层已加载的 `DiscMoveContext`，不接收 ID、不注入 Repository。

#### Scenario: 服务位置

- **WHEN** 查看移盘领域服务
- **THEN** `DiscMoveService` 位于 `org.dxy.domain.service`，`DiscMoveServiceImpl` 位于 `org.dxy.domain.service.impl`

#### Scenario: 只表达业务意图

- **WHEN** 查看 `DiscMoveService` 接口
- **THEN** 只有一个方法 `move(DiscMoveContext context)`

#### Scenario: 移盘方法

- **WHEN** 调用 `move`
- **THEN** 由实现根据上下文中的聚合/位置直接执行槽位 → 光驱、槽位 → 槽位或光驱 → 槽位

#### Scenario: 密封上下文表达方向

- **WHEN** 查看 `DiscMoveContext`
- **THEN** 它是 sealed interface，只允许 `SlotToDrive`（槽位 → 光驱）、`SlotToSlot`（槽位 → 槽位）、`DriveToSlot`（光驱 → 槽位）三种记录

#### Scenario: 还盘也是 move

- **WHEN** 上下文是 `DiscMoveContext.DriveToSlot`
- **THEN** 同一个 `move` 方法执行还盘，不增加独立接口方法

### Requirement: 原子能力按固定顺序组合

系统 SHALL 按以下顺序调用设备原子能力：

- 转筒对位（按需）
- 盘匣弹出
- 机械手取盘
- 盘匣关闭
- 机械手移动到目标位置
- 光驱弹出（目标为光驱时）
- 机械手放盘
- 光驱收回（目标为光驱时）

槽位目标使用目标盘匣打开/放盘/关闭步骤；还盘从光驱抽片取盘开始。

#### Scenario: 装盘顺序

- **WHEN** `move` 执行槽位 → 光驱
- **THEN** 依次调用 `rotateDrum`（按需）、`openMagazine`、`pickDisc`、`closeMagazine`、`carryMove`、`ejectTray`、`placeDisc`、`retractTray`

#### Scenario: 槽位移动顺序

- **WHEN** `move` 执行槽位 → 槽位
- **THEN** 依次调用源盘匣打开/取盘/关闭、移动到目标列、目标盘匣打开/放盘/关闭

#### Scenario: 还盘顺序

- **WHEN** `move` 执行光驱 → 槽位
- **THEN** 依次调用 `ejectTray`、`pickDisc`、`retractTray`、`carryMove`、`rotateDrum`（按需）、`openMagazine`、`placeDisc`、`closeMagazine`

#### Scenario: 已完成步骤

- **WHEN** 每完成一个原子步骤
- **THEN** 将其记录到结果的 `completedSteps`

### Requirement: 实现不负责持久化和事件发布

系统 SHALL 让 `DiscMoveServiceImpl` 只接收已加载的聚合上下文并驱动设备端口；不得访问 Repository、保存聚合、发布事件或开启事务。

#### Scenario: 不访问仓储

- **WHEN** 检查实现依赖
- **THEN** 只注入 `DeviceExecution`，不注入规划器或 Repository

#### Scenario: 事件返回

- **WHEN** 移盘步骤产生领域事件
- **THEN** 服务通过 `pullEvents()` 收集并通过 `DiscMoveResult.events()` 返回，由调用方发布

### Requirement: 失败立即停止

系统 SHALL 在任一步骤失败时停止后续原子动作，返回失败结果，不执行 LIFO 反向流程。

#### Scenario: 硬件失败

- **WHEN** 某个原子端口返回失败或抛出异常
- **THEN** 服务停止，返回 `success=false`、`failedStep` 和错误信息

#### Scenario: 保留已完成步骤

- **WHEN** 移盘在中途失败
- **THEN** `DiscMoveResult.completedSteps` 保留失败前已完成的步骤

#### Scenario: 不反向恢复

- **WHEN** 步骤失败
- **THEN** 领域服务不回送光盘、不重放已完成步骤；仅就地收尾，如关闭已打开盘匣、收回已弹出抽片

### Requirement: 按方向直接执行

系统 SHALL 让 `DiscMoveServiceImpl` 按密封上下文方向直接执行固定步骤；不引入 `MovePlan`、cursor 或独立规划器。

#### Scenario: 接口只暴露上下文

- **WHEN** 查看 `DiscMoveService` 接口
- **THEN** 只看到 `DiscMoveContext` 和 `DiscMoveResult`

#### Scenario: 方向分支

- **WHEN** `DiscMoveServiceImpl.move` 执行
- **THEN** 按 `SlotToDrive` / `SlotToSlot` / `DriveToSlot` 直接进入对应步骤序列

#### Scenario: 实时旋转

- **WHEN** 执行到需要转筒对位的步骤
- **THEN** 实时读取 `Device.isAlignedTo(column)`，只有未对准时才调用 `rotateDrum`

#### Scenario: 就地补偿

- **WHEN** 任一步骤失败
- **THEN** 停止后续步骤，并按已完成步骤关闭已打开盘匣、收回已弹出抽片

### Requirement: MOVE 接入领域服务

系统 SHALL 让 MOVE 任务由 `MoveTaskHandler` 直接调用 `DiscMoveService`，不创建 `ProcessInstance`；BURN/SCAN/MIGRATE 流程保持不变。

#### Scenario: MOVE 路由

- **WHEN** `TaskDispatcher` 收到 `MoveTaskCreatedEvent`
- **THEN** 调用 `MoveTaskHandler.handle(taskId)`，由处理器加载聚合并调用 `DiscMoveService.move`

#### Scenario: 成功终态

- **WHEN** `DiscMoveService` 返回成功
- **THEN** 处理器完成任务、发布事件并释放设备锁

#### Scenario: 失败终态

- **WHEN** `DiscMoveService` 返回失败
- **THEN** 处理器交给 `TaskTerminationPolicy` 收敛任务终态与资源

#### Scenario: 其他流程保持不变

- **WHEN** 运行 BURN/SCAN/MIGRATE 流程
- **THEN** 仍使用各自 Process Manager，行为不变

#### Scenario: API 保持不变

- **WHEN** 调用现有任务接口
- **THEN** 请求/响应结构不变
