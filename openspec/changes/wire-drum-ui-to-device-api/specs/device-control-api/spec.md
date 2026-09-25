## ADDED Requirements

### Requirement: 设备机构手动控制接口
系统 SHALL 提供设备各机构的手动控制 HTTP 接口，统一使用 `POST` + `@RequestBody`（不使用 `@PathVariable`/`@RequestParam`），请求 DTO 定义在 `device-job-type` 模块。

覆盖机构与命令：
- 转筒：旋转对位 `RotateDrum`、归位 `HomeDrum`
- 盘匣：拉开 `OpenMagazine`、关闭 `CloseMagazine`
- 光驱抽片：弹出 `EjectTray`、收回 `RetractTray`
- 机械手：归位 `HomeRobotArm`、清除故障 `ClearRobotFault`
- 光驱：清除故障 `ClearDriveFault`

#### Scenario: 转筒旋转对位
- **WHEN** 客户端 `POST /api/devices/drum/rotate`，body `{ "deviceId": 1, "column": 3 }`
- **THEN** 系统加载设备聚合、将第 3 列转至对准机械手，并发布 `DrumRotated` 事件
- **AND** 返回 `R.ok()`

#### Scenario: 非法列号被拒
- **WHEN** 请求 `column` 为空或超出 `0..layout.columns-1`
- **THEN** 系统返回失败结果，且不改变设备状态

#### Scenario: 盘匣开合
- **WHEN** 客户端 `POST /api/devices/magazine/open`（或 `/close`），body `{ "magazineId": 1 }`
- **THEN** 系统变更盘匣开合状态并发布 `MagazineOpened`（或 `MagazineClosed`）

#### Scenario: 光驱抽片弹出/收回
- **WHEN** 客户端 `POST /api/devices/drive/tray/eject`（或 `/tray/retract`），body `{ "driveId": 2 }`
- **THEN** 系统变更抽片状态并发布 `TrayEjected`（或 `TrayRetracted`）

#### Scenario: 机构手动命令照常发布领域事件
- **WHEN** 任一机构手动命令成功执行
- **THEN** 该命令对应领域事件 SHALL 被发布，与 Saga 触发走同一条投影链路，保证读模型一致

### Requirement: 任务命令接口
系统 SHALL 提供任务相关命令接口（统一 `POST` + `@RequestBody`）：创建刻录 `burn`、扫描 `scan`、回迁 `migrate`、移动 `move`，取消 `cancel`，异常光盘恢复 `disc/recover`，告警确认 `alarm/ack`。

#### Scenario: 创建刻录任务
- **WHEN** 客户端 `POST /api/tasks/burn`，body `{ "businessSource": "ORDER-1", "targetDriveId": 2 }`
- **THEN** 系统创建任务、发布任务创建事件并派发对应 Saga
- **AND** 返回任务结果（taskId/taskType/status）

#### Scenario: 取消任务
- **WHEN** 客户端 `POST /api/tasks/cancel`，body `{ "taskId": 100, "reason": "操作员取消" }`
- **THEN** 系统取消任务并触发资源/执行权释放

#### Scenario: 确认告警
- **WHEN** 客户端 `POST /api/tasks/alarm/ack`，body `{ "alarmId": 1, "operatorId": 7 }`
- **THEN** 系统更新告警确认状态（读模型操作，不产生领域事件）

### Requirement: 设备状态查询接口
系统 SHALL 提供设备状态查询接口，返回设备、转筒、机械手、光驱、盘匣、光盘、任务的当前状态，供 UI 展示与刷新。查询 SHALL 基于已存在的读模型视图，且 SHALL 为只读、无副作用。

#### Scenario: 查询转筒状态
- **WHEN** 客户端 `GET /api/devices/{id}/drum`
- **THEN** 返回转筒 `drumStatus` 与 `currentColumn`（当前对准机械手的列）

#### Scenario: 查询设备综合状态
- **WHEN** 客户端 `GET /api/devices/{id}/status`
- **THEN** 返回设备状态及关联的机械手/光驱/盘匣/转筒状态快照

### Requirement: 请求约定一致性
所有写接口 SHALL 使用 `@RequestBody`；资源 ID SHALL 放在请求体中；请求 DTO SHALL 定义在 `device-job-type` 的 `org.dxy.type.dto.*` 包，Controller 层 SHALL NOT 内嵌定义请求 record。

#### Scenario: Controller 不出现路径/查询参数
- **WHEN** 审查 `device-job-trigger` 下的 Controller
- **THEN** 不存在 `@PathVariable` / `@RequestParam`，写接口均以 `@RequestBody` 接收请求
