## ADDED Requirements

### Requirement: 按位置解析任务资源

系统 SHALL 接受用户提交的物理位置并在后端解析为盘匣 ID/光盘 ID，不得要求前端自行计算资源 ID。

#### Scenario: 开合盘匣按位置

- **WHEN** 请求携带 `deviceId`、`column`、`layer`、`slot`
- **THEN** 后端通过 `MagazineRepository.findByCoordinate` 解析 `magazineId`

#### Scenario: 取盘/移盘/刻录按位置

- **WHEN** 请求携带源位置 `column`、`layer`、`slot`、`discIndex`
- **THEN** 后端通过 `DiscRepository.findByPosition` 解析 `discId`

#### Scenario: 放盘使用携带盘片

- **WHEN** 请求 `targetType=DRIVE` 或 `targetType=SLOT`
- **THEN** 后端使用机械手当前携带光盘，不要求前端传 `discId`；`SLOT` 按光盘 `homeLocation` 归还

### Requirement: 后端校验所有命令

系统 SHALL 在创建任务前校验设备已注册/已激活、位置存在、资源可用和动作前置条件；不合法命令必须失败并返回错误码，不得静默丢弃。

#### Scenario: 设备未激活

- **WHEN** 设备未激活时提交任务
- **THEN** 返回 `FAILED` 和明确错误码

#### Scenario: 位置不存在

- **WHEN** 提交的列/层/盘匣/盘位不存在
- **THEN** 返回 `FAILED` 和明确错误原因

#### Scenario: 动作前置条件不满足

- **WHEN** 例如空盘位取盘或目标光驱已有盘
- **THEN** 任务创建失败或执行失败，并记录错误码

### Requirement: 设备级串行排队

系统 SHALL 按宿主设备串行执行任务；设备忙碌时新命令保持 `PENDING`，由调度器在当前任务结束后继续执行。

#### Scenario: 忙碌时提交

- **WHEN** 设备已有 `RUNNING` 任务且收到新命令
- **THEN** 新任务保存为 `PENDING`，不并发执行

#### Scenario: 当前任务结束

- **WHEN** `RUNNING` 任务进入终态
- **THEN** 调度器自动执行该设备下一条 `PENDING` 任务

### Requirement: 发布权威刻录状态

系统 SHALL 将刻录开始/完成/失败映射为 WebSocket 事件，并在设备快照中反映光驱状态。

#### Scenario: 刻录开始

- **WHEN** 产生 `BurnStartedEvent`
- **THEN** 推送 `BURN_STARTED`，光驱状态为 `BUSY`

#### Scenario: 刻录结束

- **WHEN** 产生 `BurnCompletedEvent` 或 `BurnFailedEvent`
- **THEN** 推送对应事件，光驱状态回到 `IDLE` 或 `FAULT`

### Requirement: 兼容旧请求

系统 SHALL 继续接受只携带 `discId`/`magazineId` 的旧请求，并在同时存在显式 ID 与位置时优先使用显式 ID。

#### Scenario: 旧客户端请求

- **WHEN** 请求只包含 `discId`/`magazineId`
- **THEN** 任务正常创建

#### Scenario: 同时提供 ID 与位置

- **WHEN** 请求同时包含 `discId` 和源位置
- **THEN** 后端使用 `discId`
