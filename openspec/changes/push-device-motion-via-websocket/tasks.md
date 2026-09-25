## 1. 后端依赖与装配

- [x] 1.1 `device-job-app/pom.xml` 增加 `spring-boot-starter-websocket` 依赖
- [x] 1.2 新增 `device-job-app/.../config/WebSocketConfig.java`：`@EnableWebSocket`，注册 `DeviceWebSocketHandler` 到 `/ws/devices`，设置允许来源与文本帧缓冲上限
- [x] 1.3 确认 `/ws/**` 未被现有安全/拦截配置阻断（与 REST 放行策略一致）

## 2. 后端实时通道核心（device-job-infrastructure/.../ws/）

- [x] 2.1 `DeviceSubscriptionRegistry`：会话注册/注销、`Map<sessionId, Set<deviceId>>` 与 `Map<deviceId, Set<session>>` 双向索引，会话用 `ConcurrentWebSocketSessionDecorator` 包装（发送缓冲上限 + 发送超时）
- [x] 2.2 `DeviceWebSocketHandler`（`TextWebSocketHandler`）：`afterConnectionEstablished` 注册会话；解析 `subscribe`/`unsubscribe` JSON 报文；订阅成功立即推送 `snapshot`；订阅不存在设备回 `{"type":"error"}`；`afterConnectionClosed` 清理订阅
- [x] 2.3 `DeviceIdResolver`：优先取事件自带 `deviceId`；否则 `discId → disc.device_id`、`driveId → drive.device_id`（MyBatis-Plus Service 查询）；`robotId/magazineId` 等无法解析时返回空（回退广播）
- [x] 2.4 `DeviceEventStreamPublisher`：`@Component` 订阅 `EventBus`；将领域事件按映射表转为 `event` 报文（大写下划线事件名 + payload）并**逐条立即推送**；同时把 deviceId 标记 dirty
- [x] 2.5 快照合并调度：单线程调度器在 150ms 窗口后对 dirty 设备调用 `DeviceStatusQueryService.getStatus()` 生成 `snapshot` 并推送；窗口内多次变化只推一次最新
- [x] 2.6 发送失败/心跳超时处理：发送异常即注销该会话并清理其订阅；连接空闲超时（心跳间隔）判定失效并关闭

## 3. 后端验证

- [x] 3.1 单元测试：`DeviceSubscriptionRegistry` 订阅/注销/隔离；合并调度在 150ms 内多事件只生成一次快照（mock 会话捕获报文）
- [x] 3.2 单元测试：`DeviceIdResolver` 自带/反查/回退三种路径
- [x] 3.3 集成测试：`StandardWebSocketClient` 连接 `/ws/devices`（随机端口），`subscribe` 后收到 `snapshot`；调用 `POST /api/devices/drum/rotate` 后收到 `DRUM_ROTATED` 事件与合并 `snapshot`
- [x] 3.4 `mvn clean compile` 与 domain/case/infrastructure 测试全绿

## 4. 前端实时客户端

- [x] 4.1 新增 `device-job-ui/src/api/ws/deviceStream.ts`：`DeviceStreamClient`（`connect/subscribe/unsubscribe/close`、`onSnapshot/onEvent/onOpen/onClose/onError` 回调、指数退避重连 1s→30s、JSON 收发）
- [x] 4.2 接入页面可见性：`visibilitychange` 隐藏时暂停消费/断开，恢复时重连并重新订阅
- [x] 4.3 校验开发代理：`/devicejob` 前缀剥离后 WebSocket 命中后端 `/ws/devices`（`build/proxy.ts` 已 `ws: true`，必要时补注释/显式路径）

## 5. 前端页面接线（three-drum）

- [x] 5.1 `useDrumAnimation.ts`：从 `refresh()` 抽出 `applySnapshot(status)`（layout 重建、列/光驱/机械手状态同步），新增 `applyEvent(event, payload)` 触发对应动画；`refresh()` 保留为兜底
- [x] 5.2 `index.vue`：删除 `setInterval` 轮询定时器与其清理逻辑，改由 WS 回调驱动；连接状态徽标接入 WS 状态
- [x] 5.3 断开态降级：显示"实时通道断开（已降级为手动刷新）"，手动刷新按钮调用 `query/status` 兜底
- [x] 5.4 组件卸载清理：关闭连接、清除重连定时器与可见性监听，避免重复连接/内存泄漏

## 6. 前端验证

- [x] 6.1 `npx vue-tsc --noEmit --skipLibCheck` 无新增错误（three-drum/deviceStream 相关）
- [x] 6.2 `npx eslint --ext .ts,.vue src/views/device/three-drum src/api/ws` 通过
- [ ] 6.3 联调：注册设备 → 收到 `snapshot` 渲染；旋转/抽片/抓盘按钮 → 收到 `event` 并播放动画；无 `query/*` 周期请求（DevTools Network 确认）
- [ ] 6.4 联调：手动重启后端 → 前端自动重连并重新收到 `snapshot`；隐藏/显示标签页行为正确

## 7. 文档与收尾

- [x] 7.1 `docs/设备控制接口与演示说明.md` 增补"实时通道"章节：端点、订阅/快照/事件报文格式、事件名映射、重连与降级约定
- [x] 7.2 `AGENTS.md` 增补：设备运动走 WebSocket 推送，前端不得轮询；WS 适配器位置与扩展点（多实例广播）
- [x] 7.3 回滚说明落地：恢复轮询的具体步骤（前端删除 WS 接线 + 恢复定时器）
