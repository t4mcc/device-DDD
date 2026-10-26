## 1. 服务端协议

- [ ] 1.1 `DeviceStreamMessage` 增加 `seq`
- [ ] 1.2 新增按 deviceId 的序号生成器
- [ ] 1.3 `DeviceEventStreamPublisher` 为事件分配 seq
- [ ] 1.4 `DeviceStreamSender` 发送事件/快照时携带 seq
- [ ] 1.5 订阅快照使用当前 seq

## 2. 重同步与背压

- [ ] 2.1 `DeviceWebSocketHandler` 支持 `resync` 动作
- [ ] 2.2 `resync` 返回当前状态快照
- [ ] 2.3 增加每会话有界出站队列
- [ ] 2.4 队列溢出丢弃旧事件，不关闭会话
- [ ] 2.5 快照优先于积压事件

## 3. 前端流客户端

- [ ] 3.1 `DeviceStreamClient` 记录 `lastSeq`
- [ ] 3.2 丢弃重复/旧事件
- [ ] 3.3 检测 seq 缺口并发送 `resync`
- [ ] 3.4 快照更新 `lastSeq` 并清空等待队列
- [ ] 3.5 重连后重置序号和队列
- [ ] 3.6 保留指数退避重连

## 4. Three.js 动画队列

- [ ] 4.1 新增事件动画队列，串行消费
- [ ] 4.2 快照可取消队列并重置模型
- [ ] 4.3 队列超过阈值丢弃中间事件并请求快照
- [ ] 4.4 动画时长/缓动/插值只在前端配置
- [ ] 4.5 不在事件回调里直接打断当前动画

## 5. 文档与验证

- [ ] 5.1 更新 `AGENTS.md`
- [ ] 5.2 更新 WebSocket 协议说明
- [ ] 5.3 运行 `.\mvnw.cmd -pl device-job-app -am -DskipTests compile`
- [ ] 5.4 运行 `openspec validate add-device-stream-animation-protocol`