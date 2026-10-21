## ADDED Requirements

### Requirement: 一键装盘请求只包含光盘与目标光驱

系统 SHALL 接受只包含 `discId` 与 `targetDriveId` 的装盘请求；任务 ID 由后端生成，业务来源使用后端默认值，源槽位由光盘台账解析。

#### Scenario: 提交两个 ID 创建装盘任务

- **WHEN** 调用 `POST /api/tasks/move`，请求体为 `{ "discId": 10, "targetDriveId": 1 }`
- **THEN** 后端生成新的 `taskId`，创建 `MOVE` 任务，`Task.discId = 10`、`Task.driveId = 1`，并将源槽位解析为光盘当前所在的盘匣槽位

#### Scenario: 缺少光盘 ID 或光驱 ID

- **WHEN** 请求缺少 `discId` 或 `targetDriveId`
- **THEN** 系统拒绝请求并返回明确错误，不创建任务

#### Scenario: 光盘不在库

- **WHEN** `discId` 存在但光盘不在盘匣（例如已被机械手携带或在光驱内）
- **THEN** 规划阶段失败，任务标记为 FAILED，不触发任何硬件动作

### Requirement: 装盘动作顺序

系统 SHALL 按固定顺序执行装盘动作：转筒对位（源列未对准时）、盘匣弹出、取盘、盘匣关闭、机械手移至光驱、光驱弹出、机械手放盘、光驱关闭。

#### Scenario: 源列未对准时生成完整序列

- **WHEN** `DiscMovePlanner.planLoad` 规划一次装盘且当前转筒未对准源列
- **THEN** 步骤序列为 `ROTATE_TO_SOURCE, OPEN_SOURCE, PICK_DISC, CLOSE_SOURCE, CARRY_TO_TARGET, EJECT_TRAY, PLACE_DISC, RETRACT_TRAY`

#### Scenario: 源列已对准时省略旋转

- **WHEN** 规划装盘时转筒已对准源槽位所在列
- **THEN** 步骤序列不含 `ROTATE_TO_SOURCE`，其余步骤顺序不变

### Requirement: 装盘过程的台账与事件同步

系统 SHALL 在每一步硬件动作成功后更新对应聚合（设备/盘匣/光驱/光盘）并发布领域事件，使读模型与 WebSocket 推送保持一致。

#### Scenario: 取盘后释放槽位

- **WHEN** 取盘成功并关闭源盘匣
- **THEN** 源槽位被释放，光盘状态为机械手携带，并发布 `DiscPickedEvent` / `MagazineClosedEvent`

#### Scenario: 放盘后登记光驱占用

- **WHEN** 光驱抽片收回成功
- **THEN** 目标光驱记录该光盘，光盘位置为光驱，并发布 `DiscPlacedEvent` / `TrayRetractedEvent`

### Requirement: 装盘失败处理

系统 SHALL 在任一步骤失败时停止推进计划，将任务标记失败并触发补偿；不得在硬件失败时继续后续动作。

#### Scenario: 中间步骤硬件失败

- **WHEN** 取盘、放盘、弹片或收回抽片等任一步骤返回失败
- **THEN** 任务状态为 FAILED，记录失败步骤与原因，调用补偿策略，且计划不再前进

#### Scenario: 推进前校验完成事件

- **WHEN** 收到与当前 `inFlightStep` 不匹配的完成事件
- **THEN** 系统忽略该事件并记录告警，不推进计划

### Requirement: 前端一键移盘入口

three-drum 页面 SHALL 从设备快照的 `magazines[].slots` 解析当前选中盘位的 `discId`，点击"一键移盘"时只发送 `discId` 与 `targetDriveId`。

#### Scenario: 操作员点击一键移盘

- **WHEN** 页面已选中一个有盘盘位与目标光驱，操作员点击"一键移盘"
- **THEN** 页面调用 `POST /api/tasks/move`，请求体只含 `discId` 与 `targetDriveId`，请求期间按钮禁用，失败时展示错误信息

#### Scenario: 选中盘位无盘

- **WHEN** 当前选中盘位在快照中不存在光盘
- **THEN** "一键移盘"按钮禁用，不发送请求

#### Scenario: 移盘过程实时反馈

- **WHEN** 任务执行并产生设备事件
- **THEN** 页面通过 `/ws/devices` 接收 `event` 消息并驱动盘匣、抽片、机械手与光盘动画，不轮询
