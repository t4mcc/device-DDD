## Why

three-drum 页面目前用 2 秒定时轮询 `POST /api/devices/query/status` 来刷新设备状态：设备运动本质是事件驱动的（后端领域事件 + Guava EventBus），轮询既有延迟、又持续空打数据库，Saga/任务驱动的运动也无法实时反映到页面。改为后端主动推送，UI 实时联动。

## What Changes

- 新增设备实时通道：WebSocket 端点 `/ws/devices`，**原生 WebSocket + JSON 报文**（不引入 STOMP/SockJS；前端用浏览器原生 `WebSocket`，不加 npm 依赖）
- 订阅协议：客户端连接后发送 `{"action":"subscribe","deviceId":1}`；服务端立即回推 `snapshot`（与 `query/status` **同一 `DeviceStatusVO` 载荷**），并登记订阅
- 领域事件桥接：新增 WS 适配器订阅 EventBus，把设备运动事件（转筒旋转/归位、机械手状态与取放盘、盘匣开合、抽片弹出/收回、光驱状态、设备状态与执行权）推送为 `event` 报文，驱动 UI 动画
- 快照合并：高频事件在 ~150ms 窗口内合并为一次 `snapshot` 推送，避免事件风暴
- 前端**移除 2 秒轮询**（`index.vue` 的 `setInterval` 定时器），改为 WS 订阅驱动状态刷新与动画；断线指数退避重连、页面隐藏时暂停、连接状态徽标；`useDrumAnimation.refresh` 保留为兜底加载
- `query/*` 接口保留：仅用于 WS 不可用时的兜底，并在页面明确提示"实时通道断开"
- **BREAKING**: 无（HTTP 查询/控制接口保持兼容）

## Capabilities

### New Capabilities
- `device-motion-stream`: 服务端设备实时通道：订阅协议、连接即快照、设备运动事件推送、快照合并、多客户端广播与连接生命周期
- `drum-ui-live-state`: 前端滚筒页面实时联动：WS 驱动状态与动画、零轮询、断线重连与页面可见性处理、实时通道状态展示

### Modified Capabilities
<!-- openspec/specs/ 为空，无既有能力需要修改 -->

## Impact

- 后端
  - `device-job-app`：新增 `WebSocketConfig`（注册 handler、放行 `/ws/**`）、pom 增加 `spring-boot-starter-websocket`
  - `device-job-infrastructure`：新增 `ws/` 适配器（会话注册表、订阅管理、领域事件桥接、快照合并推送）
  - 复用 `DeviceStatusQueryService.getStatus(deviceId)` 生成快照，避免重复映射
  - 覆盖事件：`DrumRotatedEvent`、`DrumHomedEvent`、`RobotStateChangedEvent`、`DiscPickedEvent`、`DiscPlacedEvent`、`DiscMovedEvent`、`DiscReturnedEvent`、`TrayEjectedEvent`、`TrayRetractedEvent`、`DriveStatusChangedEvent`、`MagazineOpenedEvent`、`MagazineClosedEvent`、`DeviceStatusChangedEvent`、`DeviceLockAcquiredEvent`、`DeviceLockReleasedEvent`
- 前端
  - 新增 `src/api/ws/deviceStream.ts`（原生 WebSocket 客户端：订阅、重连、消息分发）
  - 改 `src/views/device/three-drum/index.vue`（删除 `setInterval` 轮询定时器、连接状态与兜底提示）、`useDrumAnimation.ts`（订阅消息驱动状态/动画，`refresh` 保留为兜底）
- 文档：`docs/设备控制接口与演示说明.md` 增补实时通道章节与消息格式
- 无数据库变更；单实例内存广播（当前单后端部署；多实例需引入广播中间件，本次不做）
