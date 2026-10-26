## ADDED Requirements

### Requirement: 设备控制统一通过任务执行

系统 SHALL 让所有设备控制动作通过创建任务异步执行，不再提供同步控制接口。

#### Scenario: 打开盘匣
- **WHEN** 操作员触发拉开盘匣
- **THEN** 系统创建任务，由任务调度器执行

#### Scenario: 转筒旋转
- **WHEN** 操作员触发转筒旋转
- **THEN** 系统创建 `ROTATE_DRUM` 任务，由任务调度器执行

#### Scenario: 清除故障
- **WHEN** 操作员清除机械手或光驱故障
- **THEN** 系统创建对应任务，由任务调度器执行

### Requirement: 任务类型覆盖所有设备控制

系统 SHALL 提供以下设备控制 TaskType：

- `OPEN_MAGAZINE` / `CLOSE_MAGAZINE`
- `PICK_DISC` / `PLACE_DISC`
- `EJECT_TRAY` / `RETRACT_TRAY`
- `ROTATE_DRUM` / `HOME_DRUM`
- `MOVE_ROBOT_ARM` / `HOME_ROBOT_ARM`
- `CLEAR_ROBOT_FAULT` / `CLEAR_DRIVE_FAULT`

#### Scenario: 旋转任务
- **WHEN** 创建 `ROTATE_DRUM` 任务
- **THEN** spec 记录目标列

#### Scenario: 机械手移动任务
- **WHEN** 创建 `MOVE_ROBOT_ARM` 任务
- **THEN** spec 记录目标层和槽位

#### Scenario: 清光驱故障任务
- **WHEN** 创建 `CLEAR_DRIVE_FAULT` 任务
- **THEN** spec 记录光驱 ID

### Requirement: 设备控制器只保留注册和激活

系统 SHALL 让 `DeviceController` 只保留设备注册和激活接口；控制动作接口删除，查询由 `DeviceQueryController` 提供。

#### Scenario: 注册设备
- **WHEN** 调用 `/api/devices/register`
- **THEN** 保持同步注册行为

#### Scenario: 激活设备
- **WHEN** 调用 `/api/devices/activate`
- **THEN** 保持同步激活行为

#### Scenario: 同步控制接口
- **WHEN** 调用已删除的 `/api/devices/drum/*` 或 `/api/devices/robot/*`
- **THEN** 接口不存在

### Requirement: 任务执行器复用现有手动用例

系统 SHALL 为新增任务类型提供执行器，并复用现有手动用例执行硬件动作。

#### Scenario: 转筒旋转执行
- **WHEN** 调度 `ROTATE_DRUM` 任务
- **THEN** 执行器调用现有 `RotateDrumUseCase`

#### Scenario: 清故障执行
- **WHEN** 调度 `CLEAR_ROBOT_FAULT` 任务
- **THEN** 执行器调用现有 `ClearRobotFaultUseCase`

### Requirement: 前端统一走任务接口

系统 SHALL 让前端设备控制按钮调用任务接口，不再调用 `/api/devices/*` 控制接口。

#### Scenario: 设备控制按钮
- **WHEN** 操作员点击转筒、机械手、盘匣、光驱控制按钮
- **THEN** 前端创建对应设备动作任务

#### Scenario: 动画
- **WHEN** 任务执行并产生设备事件
- **THEN** 前端通过 WebSocket 更新动画

#### Scenario: 失败
- **WHEN** 任务失败
- **THEN** 前端展示任务错误，不播放成功动画
