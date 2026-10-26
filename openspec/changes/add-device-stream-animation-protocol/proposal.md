## Why

后端已经通过 WebSocket 推送设备事件和状态快照，但当前协议没有 `seq`、没有动画队列、没有丢包检测和重连校准。前端收到事件就立即播放动画，事件密集时会互相打断；断线重连后也没有明确的快照基准。

需要把边界固定为：后端只表达“设备发生了什么、现在什么状态”，动画时长、缓动和插值全部由前端决定。

## What Changes

- WebSocket 报文统一信封：`type`、`deviceId`、`seq`、`ts`、`payload`。
- 服务端按设备维护单调递增 `seq`；`event` 和 `snapshot` 都携带 `seq`。
- Gateway 只做订阅和协议转发，不写业务逻辑、不计算动画。
- 服务端出站队列有界；队列溢出时丢弃中间事件并保留最新快照，客户端通过 `seq` 缺口发现并校准。
- 前端 `deviceStream` 增加：
  - 重连指数退避
  - `seq` 去重 / 缺口检测
  - 快照校准
- 前端 Three.js 增加动画队列：
  - 事件串行消费
  - 快照可清空队列并重置状态
  - 队列滞后时丢弃中间事件，直接追到最新快照
- 动画时长、缓动、插值由前端配置，后端不传动画参数。
- **BREAKING** 客户端需要识别新的 `seq` 和快照语义。

## Capabilities

### New Capabilities

- `device-stream-animation-protocol`: 设备事件/快照协议、序号、重连校准和前端动画队列契约。

### Modified Capabilities

<!-- openspec/specs/ 当前为空，无既有主规格需要修改。 -->

## Impact

- `device-job-infrastructure`：`DeviceEventStreamPublisher`、`DeviceStreamSender`、`DeviceSubscriptionRegistry` 增加序号、有界队列和快照 seq。
- `device-job-ui`：`deviceStream.ts` 增加 seq/重连处理；`useDrumAnimation.ts` 增加动画队列和快照校准。
- `device-job-app`：WebSocket 配置不变。
- `device-job-trigger`：无 HTTP 接口变化。
- 测试：按当前约定暂不修改测试，后续再补协议、丢包和重连测试。
