## ADDED Requirements

### Requirement: 单步设备动作可以作为任务创建

系统 SHALL 支持通过 `TaskType` 的 `OPEN_MAGAZINE`、`CLOSE_MAGAZINE`、`PICK_DISC`、`PLACE_DISC`、`EJECT_TRAY`、`RETRACT_TRAY` 创建单步设备动作任务。

#### Scenario: 创建拉开盘匣任务
- **WHEN** 客户端提交任务类型 `OPEN_MAGAZINE`、设备 ID 和盘匣 ID
- **THEN** 系统创建任务，记录 `taskType=OPEN_MAGAZINE`、`magazineId` 和 `deviceId`

#### Scenario: 创建取盘任务
- **WHEN** 客户端提交任务类型 `PICK_DISC`、设备 ID 和光盘 ID
- **THEN** 系统创建任务，并可由光盘当前位置解析取盘源槽位

#### Scenario: 创建放盘任务
- **WHEN** 客户端提交任务类型 `PLACE_DISC`、光盘 ID，以及光驱 ID 或目标槽位
- **THEN** 系统创建任务，并记录放盘目标

#### Scenario: 创建光驱抽片任务
- **WHEN** 客户端提交任务类型 `EJECT_TRAY` 或 `RETRACT_TRAY`、设备 ID 和光驱 ID
- **THEN** 系统创建任务并记录目标光驱

### Requirement: 单步动作通过任务接口下发

系统 SHALL 提供 `POST /api/tasks/device-action`，接收 `TaskType` 单步动作并返回任务结果；请求参数必须按动作类型校验。

#### Scenario: 合法请求
- **WHEN** 请求包含受支持的单步 `TaskType` 及该动作必需的目标
- **THEN** 接口创建任务并返回 `TaskResult`

#### Scenario: 缺少必需目标
- **WHEN** 请求缺少动作所需的盘匣、光盘或光驱 ID
- **THEN** 接口拒绝请求并返回错误信息，不创建任务

#### Scenario: 不支持的任务类型
- **WHEN** 请求携带 `BURN`、`MOVE` 等非单步动作类型
- **THEN** 接口拒绝请求并返回错误信息

### Requirement: 单步动作任务复用现有手动用例

系统 SHALL 由 `DeviceActionTaskHandler` 根据动作类型调用对应的现有手动用例，不得复制硬件调用和聚合更新逻辑。

#### Scenario: 盘匣动作
- **WHEN** 任务动作为 `OPEN_MAGAZINE` 或 `CLOSE_MAGAZINE`
- **THEN** 处理器调用 `OpenMagazineUseCase` 或 `CloseMagazineUseCase`

#### Scenario: 光驱抽片动作
- **WHEN** 任务动作为 `EJECT_TRAY` 或 `RETRACT_TRAY`
- **THEN** 处理器调用 `EjectTrayUseCase` 或 `RetractTrayUseCase`

#### Scenario: 机械手动作
- **WHEN** 任务动作为 `PICK_DISC` 或 `PLACE_DISC`
- **THEN** 处理器解析光盘位置并调用 `PickDiscManualUseCase` 或 `PlaceDiscManualUseCase`

### Requirement: 单步动作任务获取设备执行权

系统 SHALL 在单步动作执行前获取设备执行权，并在任务结束后释放。

#### Scenario: 成功获取执行权
- **WHEN** 设备空闲
- **THEN** 处理器以 `taskId` 获取设备锁并执行动作

#### Scenario: 执行权被占用
- **WHEN** 设备已被其他任务锁定
- **THEN** 任务标记为 `FAILED`，错误码为 `DEVICE_LOCK_REJECTED`，不执行硬件动作

#### Scenario: 动作完成
- **WHEN** 手动用例返回成功
- **THEN** 任务标记为 `SUCCESS`，发布任务完成事件并释放设备锁

#### Scenario: 动作失败
- **WHEN** 手动用例返回失败或抛出异常
- **THEN** 任务标记为 `FAILED`，记录错误码和原因，释放设备锁

### Requirement: 单步动作任务进入任务台账

系统 SHALL 将单步动作任务投影到 `task_status_view`，`task_type` 记录具体动作并记录最终结果。

#### Scenario: 创建投影
- **WHEN** 发布 `DeviceActionTaskCreatedEvent`
- **THEN** 读模型写入具体 `task_type`（如 `PICK_DISC`）和初始状态

#### Scenario: 完成投影
- **WHEN** 单步动作任务完成
- **THEN** 读模型状态更新为 `SUCCESS`，结果可查询

#### Scenario: 失败投影
- **WHEN** 单步动作任务失败
- **THEN** 读模型状态更新为 `FAILED`，记录错误码和原因

### Requirement: 页面按钮通过任务接口下发

系统 SHALL 让页面上的盘匣、光驱、机械手维护按钮调用单步动作任务接口，而不是默认调用 `/api/devices/*`。

#### Scenario: 点击维护按钮
- **WHEN** 操作员点击拉开盘匣、关闭盘匣、弹出抽片、收回抽片、取盘或放盘按钮
- **THEN** 前端创建对应单步动作 `TaskType` 并展示任务结果

#### Scenario: 动画仍由事件驱动
- **WHEN** 单步动作任务执行并产生设备事件
- **THEN** 前端通过现有 WebSocket 事件更新动画，不新增轮询

#### Scenario: 底层维护接口保留
- **WHEN** 维护人员直接调用 `/api/devices/*`
- **THEN** 原有同步手动控制行为保持不变
