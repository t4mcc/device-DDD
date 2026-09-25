## ADDED Requirements

### Requirement: 滚筒页面零轮询
three-drum 页面 MUST NOT 使用定时器轮询设备状态；设备状态变化 SHALL 完全由实时通道推送驱动。

#### Scenario: 页面不再发起轮询
- **WHEN** 打开 three-drum 页面并保持连接可用
- **THEN** 页面不创建 `setInterval` 轮询定时器，也不周期性调用 `query/*` 接口

#### Scenario: 首次加载
- **WHEN** 页面首次打开且实时通道连接成功
- **THEN** 页面以推送的 `snapshot` 完成首次渲染（含 layout、转筒列、光驱占用、机械手状态）

### Requirement: 推送驱动的状态与动画
前端 SHALL 用 `snapshot` 更新界面状态、用 `event` 触发对应动画；两者到达后界面 MUST 与后端状态一致。

#### Scenario: 快照更新状态
- **WHEN** 收到 `snapshot`
- **THEN** 依据 `layout` 重建控件数量、依据 `currentColumn` 更新转筒角度、依据 `drives[].currentDiscId` 更新光驱占用与指示灯

#### Scenario: 事件触发动画
- **WHEN** 收到 `DRUM_ROTATED` 事件
- **THEN** 播放转筒旋转动画并停在 `toColumn`，不额外调用查询接口

#### Scenario: 他端/任务驱动的运动可见
- **WHEN** 运动由后端任务（Saga）或另一个客户端触发
- **THEN** 本页面无需任何本地操作即通过推送更新状态并播放动画

### Requirement: 断线重连与兜底提示
实时通道断开时前端 SHALL 以指数退避（上限 30s）自动重连，并 MUST 明确提示"实时通道断开"，同时提供手动刷新以调用 `query/status` 兜底。

#### Scenario: 自动重连
- **WHEN** WebSocket 意外断开
- **THEN** 前端按指数退避重连，重连成功后重新订阅并收到最新 `snapshot`

#### Scenario: 断开提示与兜底
- **WHEN** 连接处于断开状态
- **THEN** 页面显示"实时通道断开（已降级为手动刷新）"，用户点击刷新时调用 `query/status` 更新状态

#### Scenario: 命令仍可执行
- **WHEN** 实时通道断开但 HTTP 可用
- **THEN** 控制命令（注册/旋转/抽片等）仍可通过 HTTP 正常下发，命令成功后按返回结果更新状态

### Requirement: 页面可见性与资源释放
前端 SHALL 在页面隐藏时暂停实时通道（或停止消费），并在页面显示或组件卸载时正确恢复/释放连接。

#### Scenario: 页面隐藏
- **WHEN** `document.visibilityState` 变为 `hidden`
- **THEN** 前端暂停实时通道消费（或断开连接），不再产生多余推送处理

#### Scenario: 页面恢复显示
- **WHEN** 页面重新可见
- **THEN** 前端恢复连接/订阅并拉取最新 `snapshot`

#### Scenario: 组件卸载
- **WHEN** 离开 three-drum 页面（组件卸载）
- **THEN** 关闭 WebSocket 连接、取消重连定时器，无重复连接与内存泄漏
