## Context

`three-drum` 页面（Vue3 + Three.js）当前是独立演示：`useDrumAnimation` 维护本地状态（`drumState/armState/discLocation/burnState/selectedColumn/...`），按钮只改本地状态并播放动画，不调用后端。

后端已经具备：
- 设备手动机构控制：`DeviceController`（`/api/devices/*`，统一 `@RequestBody` + `device-job-type` 的 request DTO）
- 任务命令：`TaskController`（`/api/tasks/*`）
- 领域模型：`Device`（含转筒 `drumStatus/currentColumn`）、`RobotArm`、`Magazine`、`Drive`、`Disc`、`Task`
- 读模型视图与投影监听器：`drum_view`、`device_position_view`(光驱台账)、`robot_arm_view`、`magazine_view`、`disc_location_view`、`task_status_view`、`alarm_view`

缺口：没有查询接口，页面无法读取后端真实状态；页面也没有调用任何写接口。

## Goals / Non-Goals

**Goals:**
- 页面控制动作真实下发到后端命令；页面状态来自后端查询。
- 新增只读设备状态查询接口（基于现有读模型视图），供页面刷新。
- 保持既有约定：写接口 `@RequestBody` + DTO 在 `device-job-type`；领域语义不变。

**Non-Goals:**
- 不改领域聚合/命令/事件语义。
- 不做实时推送（WebSocket/SSE）；本轮用「命令响应 + 轮询/手动刷新」。
- 不引入新的前端/后端第三方依赖。
- 不覆盖生产的超时/重试/排队（沿用演示范围声明）。

## Decisions

### D1. 状态获取方式：轮询 + 命令后刷新（而非 WebSocket）
- 选择：页面在关键命令成功后调用查询接口刷新；并提供定时轮询（如 2s）兜底。
- 备选：WebSocket/SSE 推送。理由暂不采用：需要新增服务端通道与前端连接管理，超出本次「适配」范围，且演示环境以简单可靠为先。
- 理由：读模型已由 `*ViewListener` 最终一致投影，查询接口即可反映近实时状态，成本最低。

### D2. 查询接口基于读模型而非聚合
- 选择：新增 `DeviceQueryController`（`GET /api/devices/{id}/...`），直接读 `*ViewPO`/查询服务，返回 VO/DTO。
- 备选：加载聚合返回完整状态。未采用：查询不应触发聚合重建，读模型更贴合 CQRS 与性能。
- 影响：新增少量 query 用例/端口（读 Mapper 或 Service）。

### D3. 写命令与动画的关系：命令成功 → 刷新 → 据此动画
- 选择：前端先调命令，成功后 `await refresh()` 拉取状态，再把目标状态交给动画过渡（`useDrumAnimation` 的 `setArmY/setDrumAngle/...` 仍复用于渲染插值）。
- 备选：乐观更新（先动画再请求）。未采用：页面会出现“假动作”，与「页面=后端真实状态」目标冲突。
- 理由：保证「看到的 = 后端发生的」。

### D4. 任务类操作与机构类操作分流
- 选择：纯机构动作（转筒/盘匣/抽片/归位/清障）走 `/api/devices/*`；有业务语义的（抓取→交盘→刻录，或移动）走 `/api/tasks/burn|move` 创建任务，由后端 Saga 串起机械手动作链。
- 备选：前端逐机构拼完整流程。未采用：会绕过执行权锁与 Saga 编排，违反后端已建的并发/补偿设计。
- 说明：演示层可先用「创建任务」表现完整流程；细粒度机构按钮用于维护/演示单步。

### D5. 请求 DTO/VO 归属
- 选择：写请求 DTO 已在 `org.dxy.type.dto.device|task`；查询响应 VO 也放 `device-job-type`（如 `org.dxy.type.vo` 或 `dto.device`）。
- 理由：延续既有约定，前端类型与后端 DTO 一一对应。

## Risks / Trade-offs

- [轮询延迟/负载] → 轮询间隔可配置（默认 2s），页面隐藏时暂停；命令后立即刷新以降延迟。
- [读模型最终一致窗口] → 命令成功后短延迟/重试一次刷新；因设备级串行 + 投影快，窗口通常毫秒级。
- [前端状态机与后端真相对齐] → 以查询结果覆盖本地 `selectedColumn/armState/discLocation`，本地仅存“动画插值瞬时值”。
- [设备/资源未初始化] → 页面进入时先查状态；无设备时提示先注册/初始化，禁用操作。
- [接口失败] → 统一错误提示；失败不播放动画、不改显示状态（D3）。

## Migration Plan

1. 后端先加只读查询接口（不影响既有写接口）。
2. 前端加 `deviceControl.ts` API 层与类型。
3. 改造 `three-drum` 页面按钮与状态绑定；保留 `useDrumModel`（几何）与动画插值能力。
4. 联调：启动后端 + 前端，验证「点按钮 → 后端事件 → 查询 → 3D 反映」。
5. 回滚：查询接口与前端调用相对独立；如需回退，前端切回本地动画即可（不涉及数据迁移）。

## Open Questions

- 查询接口是否需要鉴权/权限（沿用若依 admin 的会话，还是独立开放）？
- 页面刷新用「轮询」还是后续升级为 SSE？（当前默认轮询）
- 演示默认设备/资源（device 1、若干 drive/magazine）由谁初始化——注册接口、Flyway 种子，还是手动造数？
