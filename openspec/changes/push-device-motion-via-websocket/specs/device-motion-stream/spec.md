## ADDED Requirements

### Requirement: WebSocket 设备实时通道与订阅协议
系统 SHALL 提供原生 WebSocket 端点 `/ws/devices`，以 UTF-8 JSON 文本帧交互；客户端连接后 MUST 发送订阅报文登记关注的设备。

- 订阅报文：`{"action":"subscribe","deviceId":1}`
- 取消订阅：`{"action":"unsubscribe","deviceId":1}`
- 服务端错误报文：`{"type":"error","message":"..."}`

#### Scenario: 订阅成功
- **WHEN** 客户端连接 `/ws/devices` 并发送 `{"action":"subscribe","deviceId":1}`
- **THEN** 服务端登记该会话的订阅，并立即推送该设备的 `snapshot` 报文

#### Scenario: 订阅不存在的设备
- **WHEN** 客户端订阅一个数据库中不存在的 deviceId
- **THEN** 服务端返回 `{"type":"error","message":"设备不存在: <id>"}`，且不登记订阅

#### Scenario: 取消订阅
- **WHEN** 客户端已订阅 deviceId=1，随后发送 `{"action":"unsubscribe","deviceId":1}`
- **THEN** 服务端移除订阅，之后该设备的运动事件不再推送给该会话

#### Scenario: 连接关闭清理
- **WHEN** WebSocket 连接关闭或异常断开
- **THEN** 服务端移除该会话及其全部订阅，不产生资源泄漏

### Requirement: 连接即推送设备快照
订阅成功后系统 SHALL 立即推送一次完整设备快照，其载荷 MUST 与 `POST /api/devices/query/status` 返回的 `DeviceStatusVO` 结构一致。

快照报文结构：`{"type":"snapshot","deviceId":1,"ts":<epochMillis>,"payload":<DeviceStatusVO>}`，payload 含 `model`、`layout`、`drumStatus`、`currentColumn`、`drives`、`robots`、`magazines`。

#### Scenario: 快照字段完整
- **WHEN** 客户端订阅设备并收到 `snapshot`
- **THEN** `payload` 含 `deviceId`、`model`、`layout{columns,layers,magazinesPerLayer,slotsPerMagazine,drives}`、`drives`、`robots`、`magazines`

#### Scenario: 快照与查询接口一致
- **WHEN** 同一时刻分别取 `snapshot.payload` 与 `query/status` 的返回
- **THEN** 两者字段与取值一致（同一 `DeviceStatusQueryService.getStatus` 生成）

### Requirement: 设备运动事件实时推送
系统 SHALL 将设备运动相关的领域事件转换为 `event` 报文并推送给该设备的订阅者，用于驱动界面联动与动画。

事件报文结构：`{"type":"event","event":"<事件名>","deviceId":1,"ts":<epochMillis>,"payload":{...}}`。事件名 MUST 至少覆盖：转筒旋转/归位、机械手状态变化、光盘抓取/放置/移动/归还、抽片弹出/收回、光驱状态变化、盘匣开合、设备状态变化、设备执行权获取/释放。

#### Scenario: 转筒旋转推送
- **WHEN** 设备发生 `DrumRotatedEvent`（fromColumn→toColumn）
- **THEN** 订阅该设备的客户端收到 `event` 报文，`event` 为 `DRUM_ROTATED` 且 payload 含 `fromColumn`、`toColumn`

#### Scenario: 抓盘与放盘推送
- **WHEN** 发生 `DiscPickedEvent` 或 `DiscPlacedEvent`
- **THEN** 客户端收到 `DISC_PICKED` / `DISC_PLACED` 报文，payload 含 `discId`、`robotId`，放置事件另含 `targetType` 与 `targetRef`

#### Scenario: 盘匣开合推送
- **WHEN** 发生 `MagazineOpenedEvent` 或 `MagazineClosedEvent`
- **THEN** 客户端收到 `MAGAZINE_OPENED` / `MAGAZINE_CLOSED` 报文，payload 含 `magazineId`

#### Scenario: 设备状态与执行权推送
- **WHEN** 发生 `DeviceStatusChangedEvent`、`DeviceLockAcquiredEvent` 或 `DeviceLockReleasedEvent`
- **THEN** 客户端收到对应事件报文，payload 含状态或 `taskId`、`lockOwnerTaskId`

### Requirement: 高频事件快照合并
系统 SHALL 对同一设备在 150ms 窗口内的连续运动事件做快照合并，窗口结束时最多推送一次最新 `snapshot`；`event` 报文 MUST 逐条推送不合并、不丢弃。

#### Scenario: 事件风暴合并为一次快照
- **WHEN** 150ms 内同一设备连续发生多条运动事件
- **THEN** `event` 报文逐条推送，且窗口结束仅推送一条包含最新状态的 `snapshot`

#### Scenario: 合并不丢失最终状态
- **WHEN** 合并窗口内设备状态多次变化
- **THEN** 合并后的 `snapshot` 反映窗口内最后一次变化的结果

### Requirement: 多客户端广播与订阅隔离
系统 SHALL 支持多客户端同时订阅，事件与快照 MUST 只推送给订阅了对应 deviceId 的会话，不得跨设备泄漏。

#### Scenario: 订阅隔离
- **WHEN** 客户端 A 订阅 deviceId=1、客户端 B 订阅 deviceId=2，设备 1 发生运动
- **THEN** 仅客户端 A 收到该事件，客户端 B 不收到

#### Scenario: 单设备多客户端
- **WHEN** 两个客户端都订阅 deviceId=1
- **THEN** 两者都能收到该设备的 `event` 与 `snapshot`

### Requirement: 连接生命周期与心跳
系统 SHALL 维护会话生命周期：定期发送心跳（ping）以探测连接，长时间无响应或发送失败的会话 MUST 被清理。

#### Scenario: 心跳探测
- **WHEN** 连接空闲超过心跳间隔
- **THEN** 服务端发送 ping 帧，客户端以 pong 应答，连接保持

#### Scenario: 失效会话清理
- **WHEN** 会话发送帧失败或心跳超时
- **THEN** 服务端关闭并移除该会话，其订阅一并清除

#### Scenario: 并发发送安全
- **WHEN** 同一会话同时收到事件推送与快照推送
- **THEN** 服务端串行化发送（会话装饰器），不出现并发写同一 WebSocket 导致的异常
