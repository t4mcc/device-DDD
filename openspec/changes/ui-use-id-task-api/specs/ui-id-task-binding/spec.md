## ADDED Requirements

### Requirement: UI 从快照解析资源 ID

系统 SHALL 让 UI 只通过设备快照/事件中的数据解析当前选中的 `magazineId`、`discId`，不得要求后端额外提供位置命令接口。

#### Scenario: 选中盘匣

- **WHEN** 用户选中某列/层/盘匣
- **THEN** UI 从快照 `magazines` 中匹配对应盘匣并取出 `magazineId`

#### Scenario: 选中盘位

- **WHEN** 用户选中某张光盘
- **THEN** UI 从快照 `magazine.slots` 的 `slot:discId` 中取出 `discId`

#### Scenario: 机械手携带盘片

- **WHEN** 需要交盘或还盘
- **THEN** UI 从快照 `robots[].carryingDiscId` 取当前携带的 `discId`

### Requirement: UI 调用公开 ID 接口

系统 SHALL 让 UI 通过 `/api/tasks/**` 提交任务请求，请求体只包含资源 ID；不得再使用 `/api/ui/tasks/**` 位置接口。

#### Scenario: 一键移盘

- **WHEN** 用户点击一键移盘
- **THEN** UI 发送 `discId` 与 `targetDriveId`

#### Scenario: 开合盘匣

- **WHEN** 用户点击开匣或关匣
- **THEN** UI 发送 `deviceId` 与 `magazineId`

### Requirement: 未解析到 ID 时仍提交

系统 SHALL 在快照尚未给出对应 ID 时仍允许点击，并把缺失 ID 原样提交，由后端返回明确失败，不得在前端静默丢弃操作或禁用控件。

#### Scenario: 空盘位取盘

- **WHEN** 选中盘位在快照中没有 `discId`
- **THEN** UI 仍发送取盘请求（`discId` 为空），后端返回失败原因

#### Scenario: 设备未注册

- **WHEN** 尚未收到设备快照
- **THEN** 所有按钮仍可点击，请求由后端校验

### Requirement: UI 仍不包含任务规则

系统 SHALL NOT 在 UI 实现设备状态、动作前置条件或资源合法性判断；ID 查表只用于组装请求，不用于允许/禁止操作。

#### Scenario: 任务执行中

- **WHEN** 设备已有运行中任务
- **THEN** UI 不检查本地任务状态，仍发送请求，由后端排队

#### Scenario: 无 can 判断

- **WHEN** 检查 `useDrumAnimation.ts`
- **THEN** 不存在 `canRotate/canPick/canBurn` 等规则函数
