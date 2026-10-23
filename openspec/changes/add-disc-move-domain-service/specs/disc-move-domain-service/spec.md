## ADDED Requirements

### Requirement: 领域层提供移盘服务接口与实现

系统 SHALL 在 `org.dxy.domain.service` 提供 `DiscMoveService` 接口，并在 `org.dxy.domain.service.impl` 提供 `DiscMoveServiceImpl` 实现；接口只表达业务意图，接收 `discId`、源位置、目标位置。

#### Scenario: 服务位置

- **WHEN** 查看移盘领域服务
- **THEN** `DiscMoveService` 位于 `org.dxy.domain.service`，`DiscMoveServiceImpl` 位于 `org.dxy.domain.service.impl`

#### Scenario: 只表达业务意图

- **WHEN** 查看 `DiscMoveService` 接口
- **THEN** 只有一个方法 `move(DiscId discId, DiscLocation from, DiscLocation to)`

#### Scenario: 移盘方法

- **WHEN** 调用 `move`
- **THEN** 由实现解析聚合、规划并执行槽位 → 光驱、槽位 → 槽位或光驱 → 槽位

#### Scenario: 还盘也是 move

- **WHEN** `from` 是光驱、`to` 是槽位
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

系统 SHALL 让 `DiscMoveServiceImpl` 只读取聚合/仓储并驱动设备端口；不得保存聚合、发布事件或开启事务。

#### Scenario: 只读仓储

- **WHEN** 检查实现依赖
- **THEN** 可以注入 Repository 读取光盘/设备/盘匣/光驱，但不调用 save/update/delete

#### Scenario: 事件返回

- **WHEN** 移盘步骤产生领域事件
- **THEN** 服务通过 `pullEvents()` 收集并通过 `DiscMoveResult.events()` 返回，由调用方发布

### Requirement: 失败立即停止

系统 SHALL 在任一步骤失败时停止后续原子动作，返回失败结果，不执行逆向补偿。

#### Scenario: 硬件失败

- **WHEN** 某个原子端口返回失败或抛出异常
- **THEN** 服务停止，返回 `success=false`、`failedStep` 和错误信息

#### Scenario: 保留已完成步骤

- **WHEN** 移盘在中途失败
- **THEN** `DiscMoveResult.completedSteps` 保留失败前已完成的步骤

#### Scenario: 不反向恢复

- **WHEN** 步骤失败
- **THEN** 领域服务不关闭已打开盘匣、不送回光盘、不收回抽片

### Requirement: 规划与执行业务意图分离

系统 SHALL 由 `DiscMovePlanner` 负责前置校验和 `MovePlan` 规划，由 `DiscMoveServiceImpl` 在 `move(discId, from, to)` 内部调用规划器并执行；接口不暴露 `MovePlan`/`DiscMoveContext`/`DeviceExecution`。

#### Scenario: 接口不暴露实现细节

- **WHEN** 查看 `DiscMoveService` 接口
- **THEN** 只看到 `DiscId`、`DiscLocation` 和 `DiscMoveResult`

#### Scenario: 实现使用规划器

- **WHEN** `DiscMoveServiceImpl.move` 执行
- **THEN** 根据 `from`/`to` 解析聚合，调用 `DiscMovePlanner` 生成 `MovePlan` 后执行

#### Scenario: 步骤类型

- **WHEN** 执行 `MovePlan`
- **THEN** 按 `MoveStep` 的枚举顺序执行对应原子能力

### Requirement: 不改动现有流程

系统 SHALL 在本次变更中只新增领域服务与契约测试，不改变现有 Process Manager、HTTP API、领域事件或数据库。

#### Scenario: PM 保持不变

- **WHEN** 运行现有 BURN/SCAN/MIGRATE/MOVE 流程
- **THEN** 仍使用现有 actions，行为不变

#### Scenario: API 保持不变

- **WHEN** 调用现有任务接口
- **THEN** 请求/响应结构不变
