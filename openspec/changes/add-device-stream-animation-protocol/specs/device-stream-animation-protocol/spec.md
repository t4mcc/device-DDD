## ADDED Requirements

### Requirement: 实时报文携带设备序号

系统 SHALL 为每个设备的 `event` 和 `snapshot` 报文携带单调递增的 `seq`。

#### Scenario: 事件序号
- **WHEN** 服务端推送设备事件
- **THEN** 报文包含该设备的递增 `seq`

#### Scenario: 快照序号
- **WHEN** 服务端推送状态快照
- **THEN** 快照包含当前设备的最新 `seq`

#### Scenario: 序号隔离
- **WHEN** 同时存在多个设备
- **THEN** 每个设备的 `seq` 独立递增

### Requirement: 客户端处理重复和缺口

系统 SHALL 让前端丢弃旧序号事件，并在检测到序号缺口时请求快照校准。

#### Scenario: 重复事件
- **WHEN** 收到 `seq <= lastSeq` 的事件
- **THEN** 前端忽略该事件

#### Scenario: 序号缺口
- **WHEN** 收到 `seq > lastSeq + 1`
- **THEN** 前端请求 `resync` 并等待快照

#### Scenario: 旧快照
- **WHEN** 快照的 `seq` 小于当前 `lastSeq`
- **THEN** 前端忽略该快照

### Requirement: 快照用于初始化和重连校准

系统 SHALL 在订阅、重连、缺口或队列溢出时使用最新快照校准设备状态。

#### Scenario: 首次订阅
- **WHEN** 客户端订阅设备
- **THEN** 服务端发送带当前 `seq` 的快照

#### Scenario: 重连
- **WHEN** WebSocket 重连
- **THEN** 客户端清空动画队列并等待新快照

#### Scenario: 队列溢出
- **WHEN** 动画队列超过阈值
- **THEN** 前端丢弃中间事件并请求快照校准

### Requirement: 有界出站队列

系统 SHALL 对每个 WebSocket 会话使用有界出站队列；队列满时丢弃中间事件而不是无限积压。

#### Scenario: 出站过载
- **WHEN** 会话队列达到上限
- **THEN** 丢弃最旧事件并保留最新状态/快照

#### Scenario: 不关闭会话
- **WHEN** 队列发生丢弃
- **THEN** 连接保持，客户端通过 `seq` 缺口发现并 resync

### Requirement: 前端串行动画队列

系统 SHALL 让 Three.js 动画按事件顺序串行消费，快照可以重置队列。

#### Scenario: 串行播放
- **WHEN** 连续收到多个设备事件
- **THEN** 前端按顺序逐个播放动画，不互相打断

#### Scenario: 快照重置
- **WHEN** 应用快照
- **THEN** 取消当前队列并按快照重置模型

#### Scenario: 动画参数
- **WHEN** 后端推送事件
- **THEN** 后端不传动画时长/缓动/插值参数，前端自行决定

### Requirement: Gateway 只做协议转发

系统 SHALL 让 WebSocket Gateway 只处理订阅、序号和协议转发，不写业务规则或动画逻辑。

#### Scenario: 订阅
- **WHEN** 客户端 subscribe
- **THEN** Gateway 注册订阅并发送快照

#### Scenario: 重同步
- **WHEN** 客户端 resync
- **THEN** Gateway 查询当前状态并发送快照

#### Scenario: 业务边界
- **WHEN** 查看 Gateway
- **THEN** 不包含动画、任务调度或设备状态规则
