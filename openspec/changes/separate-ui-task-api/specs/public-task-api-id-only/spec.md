## ADDED Requirements

### Requirement: 公开任务请求只使用资源 ID

系统 SHALL 让 `/api/tasks/**` 的任务请求只接受 `discId`、`magazineId`、`driveId` 等资源 ID，不得暴露 `column/layer/slot/discIndex` 等设备物理坐标。

#### Scenario: 移盘请求

- **WHEN** 外部调用方创建移盘任务
- **THEN** 请求只包含 `discId` 与 `targetDriveId`

#### Scenario: 取盘请求

- **WHEN** 外部调用方创建取盘任务
- **THEN** 请求只包含 `deviceId` 与 `discId`

#### Scenario: 开合盘匣请求

- **WHEN** 外部调用方创建开/关盘匣任务
- **THEN** 请求只包含 `deviceId` 与 `magazineId`

### Requirement: 放盘使用 ID 与后端原位

系统 SHALL 让公开放盘请求使用 `deviceId`、`discId` 与可选 `driveId`；未指定 `driveId` 时按光盘的原位归还，不由调用方提供槽位坐标。

#### Scenario: 交盘到光驱

- **WHEN** 请求包含 `discId` 与 `driveId`
- **THEN** 后端创建交盘任务

#### Scenario: 归还盘匣

- **WHEN** 请求包含 `discId` 但不包含 `driveId`
- **THEN** 后端按该光盘的 `homeLocation` 归还

### Requirement: 公开 API 校验资源 ID

系统 SHALL 校验公开请求中的 `discId`/`magazineId`/`driveId` 是否存在；不存在时返回失败和明确错误原因，不得静默忽略。

#### Scenario: 光盘不存在

- **WHEN** 公开请求携带不存在的 `discId`
- **THEN** 返回失败并说明光盘不存在

#### Scenario: 盘匣不存在

- **WHEN** 公开请求携带不存在的 `magazineId`
- **THEN** 返回失败并说明盘匣不存在

### Requirement: 公开契约不随设备几何变化

系统 SHALL 保持公开任务请求结构独立于 `layout`；设备列/层/盘匣数量变化不得要求外部调用方修改请求。

#### Scenario: 布局变化

- **WHEN** 设备型号或盘匣布局发生变化
- **THEN** 公开 `/api/tasks/**` 的请求字段保持不变
