## ADDED Requirements

### Requirement: 设备列表是唯一读取接口

系统 SHALL 只通过 `GET /api/devices` 提供设备读取；列表项 SHALL 一次包含设备摘要、光驱列表、机械手、转筒结构和盘匣/光盘槽位，不得要求 UI 再调用 `/api/devices/query/*` 分散接口。

#### Scenario: 查询设备列表

- **WHEN** 调用 `GET /api/devices`
- **THEN** 返回全部设备，每项包含 `drives`、`robots`、转筒列/层/盘匣/槽位/当前列/状态，以及 `magazines[].slots`

#### Scenario: 没有设备

- **WHEN** 设备表为空
- **THEN** 返回空列表，UI 显示“未注册”状态

#### Scenario: 目标几何

- **WHEN** 查询目标型号设备
- **THEN** 返回 6 列 × 12 层 × 5 盘匣/层 × 12 盘/盘匣（360 盘匣 / 4320 光盘位）的结构

#### Scenario: 不调用分散查询

- **WHEN** UI 渲染设备页
- **THEN** 只请求 `GET /api/devices`（实时更新走 WebSocket），不调用 `/query/status|drum|drives|robots|magazines|discs`

### Requirement: 添加设备

系统 SHALL 提供 `POST /api/devices`：读取 PLC 型号后为指定/生成的设备 ID 建立设备、光驱、盘匣、光盘及台账；设备 ID 已存在时失败。

#### Scenario: 添加新设备

- **WHEN** 提交未占用的设备 ID、IP、端口
- **THEN** 后端读取型号并完成整台设备建档，返回设备状态

#### Scenario: 设备 ID 重复

- **WHEN** 提交已存在的设备 ID
- **THEN** 返回失败并说明设备已存在，不覆盖原设备资源

#### Scenario: PLC 型号读取失败

- **WHEN** PLC 无法返回型号
- **THEN** 返回失败，不产生部分建档数据

### Requirement: 删除设备

系统 SHALL 提供 `DELETE /api/devices/{deviceId}`：在设备空闲、无运行中/待执行任务、无设备锁时删除设备及其光驱、盘匣、光盘和台账视图。

#### Scenario: 空闲设备删除

- **WHEN** 设备无活动任务且未持锁
- **THEN** 删除设备资源、台账与设备记录，设备从列表和快照中消失

#### Scenario: 设备忙碌

- **WHEN** 设备存在 `RUNNING`/`PENDING` 任务或持有执行权
- **THEN** 拒绝删除并返回明确原因，资源保持不变

#### Scenario: 删除后历史任务

- **WHEN** 设备删除成功
- **THEN** 历史任务记录保留，不作为设备资源删除

### Requirement: 删除的事务性

系统 SHALL 在同一事务内完成设备、光驱、盘匣、光盘及台账视图的删除；任一步失败时不得留下半删除状态。

#### Scenario: 删除中途异常

- **WHEN** 删除过程中数据库异常
- **THEN** 事务回滚，设备与资源仍完整存在
