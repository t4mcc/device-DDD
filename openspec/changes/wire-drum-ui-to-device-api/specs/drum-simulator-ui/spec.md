## ADDED Requirements

### Requirement: 页面动作下发后端命令
`three-drum` 3D 模拟器页面的每个控制按钮 SHALL 调用 `device-control-api` 的对应后端命令，而不是仅执行本地动画。

映射：
- 选列「滚筒旋转对位」→ `POST /api/devices/drum/rotate`
- 「归位/重置」→ `POST /api/devices/drum/home`、`POST /api/devices/robot/home`
- 「盘匣开/关」→ `POST /api/devices/magazine/open|close`
- 「光驱抽片弹/收」→ `POST /api/devices/drive/tray/eject|retract`
- 「机械手清除故障」「光驱清除故障」→ `POST /api/devices/robot/clear-fault`、`POST /api/devices/drive/clear-fault`
- 「抓取 / 向后交盘 / 归还 / 刻录」→ 创建任务 `POST /api/tasks/burn|move`（或对应命令）

#### Scenario: 点击列按钮下发旋转命令
- **WHEN** 用户在页面点击 `Col 3`
- **THEN** 前端调用 `POST /api/devices/drum/rotate`（column=2，0 基）
- **AND** 请求成功后才更新页面「滚筒当前列」显示，失败则提示错误且不改变显示

#### Scenario: 点击抓取/交盘创建任务
- **WHEN** 用户完成取盘装载交互并点击「开始刻录」
- **THEN** 前端调用 `POST /api/tasks/burn`（携带目标光驱/业务来源）
- **AND** 依据返回的任务结果与后续状态刷新驱动 3D 动画

### Requirement: 页面状态来自后端
页面展示的状态（滚筒对位列、机械手状态/Z 轴、光盘位置、光驱状态、刻录/任务状态）SHALL 来源于后端查询或命令响应，SHALL NOT 仅由前端本地枚举作为唯一真相。

#### Scenario: 状态刷新反映后端
- **WHEN** 页面刷新或轮询 `GET /api/devices/{id}/status`
- **THEN** 滚筒当前列、机械手状态、光驱/光盘位置显示与后端返回一致

#### Scenario: 命令失败不产生“假动画”
- **WHEN** 任一后端命令返回失败
- **THEN** 页面对应 3D 动画 SHALL NOT 播放，并提示失败原因

### Requirement: 交互门控与错误处理
页面 SHALL 依据当前状态禁用非法操作（如设备未注册、目标列/层越界、命令进行中），并对后端错误给出可见提示。

#### Scenario: 命令进行中禁用重复点击
- **WHEN** 一次命令请求尚未返回
- **THEN** 相关按钮 SHALL 处于禁用态，避免重复下发

#### Scenario: 后端不可达
- **WHEN** 后端接口请求失败（网络/500/业务错误）
- **THEN** 页面 SHALL 提示错误信息，并保持状态与后端一致性（不进入错误动画态）
