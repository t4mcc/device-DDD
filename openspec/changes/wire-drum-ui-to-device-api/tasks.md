## 1. 后端：设备状态查询接口（只读）

- [x] 1.1 在 `device-job-type` 定义查询响应 VO/DTO：转筒（drumStatus, currentColumn）、机械手（status, carryingDiscId, zPosition）、光驱（driveId, status, currentDiscId, trayState）、盘匣（magazineId, openState, slots）、光盘（discId, status, currentLocation, currentDriveId）、设备综合状态
- [x] 1.2 在 `device-job-case` 新增查询用例/端口（如 `QueryDeviceStatusUseCase` / `QueryDrumStatusUseCase`），基于读模型（`*ViewPO` / `*ViewMapper`）实现
  > 说明：因 `infrastructure` 未依赖 `case`（case 依赖被注释），查询下沉为 `infrastructure` 的 `DeviceStatusQueryService`（读读模型），trigger 直接调用；语义等同（只读、基于读模型）。
- [x] 1.3 新增 `DeviceQueryController`：`GET /api/devices/{id}/status`、`/drum`、`/drives`、`/robots`、`/magazines`（只读，无副作用）
  > 说明：为遵守「统一 @RequestBody、无 @PathVariable/@RequestParam」约定，改为 `POST /api/devices/query/*`，设备ID放请求体。
- [x] 1.4 确认查询接口返回结构与 `device-job-ui` 类型对齐（字段命名一致）

## 2. 后端：约定与校验复核

- [x] 2.1 复核 `DeviceController`/`TaskController`：全部 `@RequestBody`，无 `@PathVariable`/`@RequestParam`
- [x] 2.2 复核 request DTO 均位于 `device-job-type`（`org.dxy.type.dto.device|task`）
- [x] 2.3 演示所需设备/资源初始化方式确定（注册接口 or 造数），并在 README/说明中记录（见 `docs/设备控制接口与演示说明.md`）

## 3. 前端：API 层

- [x] 3.1 新增 `src/api/modules/deviceControl.ts`，封装 `/api/devices/*`（drum rotate/home、magazine open/close、tray eject/retract、robot home/clear-fault、drive clear-fault）与查询接口（status/drum/drives/robots/magazines）
- [x] 3.2 新增 `src/api/modules/taskControl.ts`（或在 deviceControl 内）封装 `/api/tasks/burn|scan|migrate|move|cancel|disc/recover|alarm/ack`
- [x] 3.3 在 `src/api/interface` 定义请求/响应类型（与 type 模块 DTO 对应：`src/api/interface/deviceControl.ts`）

## 4. 前端：3D 页面适配

- [x] 4.1 `useDrumAnimation` 增加 `refresh()`：调用查询接口，把后端状态映射到 `selectedColumn/armState/discLocation/burnState/driveState`
- [x] 4.2 控制按钮改为「命令成功 → refresh → 播放过渡动画」；失败提示且不播放动画、不改显示
- [x] 4.3 机构按钮绑定：列旋转→`RotateDrum`、归位→`HomeDrum/HomeRobotArm`、盘匣开合→`Magazine open/close`、抽片→`Tray eject/retract`、清障→`clear-fault`
- [x] 4.4 任务类按钮绑定：抓取/交盘/刻录→`POST /api/tasks/burn`（或 move）；还盘→对应命令；取消→`/cancel`
  > 说明：抓取/交盘/归还保留本地物理步骤动画（对应任务内 Saga 动作链）；「开始刻录」创建刻录任务（后端 Saga 驱动真实动作）。
- [x] 4.5 交互门控：请求进行中禁用按钮；越界（列/层）禁用；后端不可达提示
- [x] 4.6 轮询/刷新策略：页面可见时定时刷新（可配置，默认 2s），隐藏时暂停

## 5. 联调与验证

- [ ] 5.1 启动后端 + 前端，验证「点列按钮 → DrumRotated → 查询 → 滚筒 3D 旋转到该列」
- [ ] 5.2 验证盘匣/抽片/归位/清障按钮对应后端事件与读模型更新
- [ ] 5.3 验证创建刻录任务后，页面状态与 `task_status_view`/光驱台账一致
- [ ] 5.4 验证失败路径（非法列号、后端不可达）不产生假动画且有提示
  > 5.1–5.4 需运行环境（MySQL + 前端 + 浏览器），当前环境不具备，待联调时执行。
- [x] 5.5 运行 `mvnw clean compile` 与前端 `eslint`/`vue-tsc`，确保无错误

## 6. 文档

- [x] 6.1 更新接口清单说明（/api/devices/*、/api/tasks/*、查询接口）与页面-命令映射表（`docs/设备控制接口与演示说明.md`）
- [x] 6.2 记录演示初始化步骤（注册设备、造资源、进入页面）

## 7. 补充：注册返回完整设备信息 + 按布局渲染

- [x] 7.1 POST /api/devices/register 返回 DeviceStatusVO（含 model+layout+drives+robots）：用例读 PLC 型号后交给基础设施层（DeviceProvisionPort），由其按型号默认配置（infra `DeviceModelRegistry`）在同一事务建立 device/robot_arm/drive/magazine/disc 及台账视图
- [x] 7.2 前端按返回的 layout 重建 3D 几何与控件数量（列/层/盘匣/光驱不写死）
- [x] 7.3 设备后端独立代理 /devicejob → :8081（修正 baseURL /api/admin 打错端口）
- [x] 7.4 注册流程改为「PLC 返回型号 → 按型号默认配置建档」：device.model/drives 落库（V26），前端去掉光驱数输入并显示型号
