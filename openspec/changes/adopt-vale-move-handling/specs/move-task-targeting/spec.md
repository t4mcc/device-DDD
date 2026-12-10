## ADDED Requirements

### Requirement: 移盘任务使用显式目标位置

MOVE 任务 SHALL 用 `MoveTarget` 表达目标，目标只能是盘匣槽位或光驱；MUST NOT 用隐式原盘匣作为唯一目标。

#### Scenario: 移到盘匣槽位

- **WHEN** 创建 MOVE 任务并指定 `targetMagazineId` 与 `targetSlotIndex`
- **THEN** 任务规格保存目标为槽位
- **AND** 执行时把光盘从当前位置移到该槽位

#### Scenario: 移到光驱

- **WHEN** 创建 MOVE 任务并只指定 `targetDriveId`
- **THEN** 任务规格保存目标为光驱
- **AND** 执行时把光盘从当前位置移入该光驱

#### Scenario: 未指定目标

- **WHEN** 创建 MOVE 任务既没有目标槽位也没有目标光驱
- **THEN** 拒绝创建并返回可读原因

### Requirement: 源位置由光盘当前位置推导

MOVE 任务 MUST NOT 接受调用方传入的源位置；执行时 SHALL 以光盘聚合记录的当前位置作为源。

#### Scenario: 槽位内光盘

- **WHEN** 光盘当前位置是盘匣槽位
- **THEN** 源位置为该盘匣与槽位

#### Scenario: 光驱内光盘

- **WHEN** 光盘当前位置是光驱
- **THEN** 源位置为该光驱

#### Scenario: 位置未知

- **WHEN** 光盘当前位置不是盘匣槽位或光驱
- **THEN** 任务失败并返回 `DISC_LOCATION_UNKNOWN`

### Requirement: 同位置短路

源位置与目标位置相同时，系统 SHALL 直接完成任务，MUST NOT 执行任何硬件动作。

#### Scenario: 光盘已在目标槽位

- **WHEN** 光盘当前位置等于任务目标槽位
- **THEN** 任务立即完成
- **AND** 不创建移盘流程

#### Scenario: 光盘已在目标光驱

- **WHEN** 光盘当前位置等于任务目标光驱
- **THEN** 任务立即完成
- **AND** 不发布硬件命令

### Requirement: 目标槽位校验

创建 MOVE 任务时 SHALL 校验目标盘匣存在、属于任务设备、槽位号在设备拓扑范围内且槽位为空（或已被同一张光盘占用）。

#### Scenario: 目标槽位已被其他光盘占用

- **WHEN** 目标槽位已有另一张光盘
- **THEN** 拒绝创建并返回 `TARGET_SLOT_OCCUPIED`

#### Scenario: 槽位号越界

- **WHEN** `targetSlotIndex` 小于 1 或大于 `slotsPerMagazine`
- **THEN** 拒绝创建并返回可读原因

#### Scenario: 跨设备

- **WHEN** 目标盘匣或光驱不属于任务设备
- **THEN** 拒绝创建并返回跨设备原因

### Requirement: 非法移动拒绝

系统 SHALL 拒绝无法由机械手完成的移动，并返回明确错误码。

#### Scenario: 光驱到光驱

- **WHEN** 源与目标都是不同光驱
- **THEN** 任务失败并返回 `MOVE_DRIVE_TO_DRIVE_UNSUPPORTED`

#### Scenario: 机械手携带中

- **WHEN** 光盘当前位置为机械手携带中
- **THEN** 任务失败并返回 `DISC_LOCATION_UNKNOWN`

### Requirement: 旧请求兼容

只传 `discId` 与 `targetDriveId` 的旧请求 SHALL 继续可用；光驱还盘仍以光盘原盘匣槽位为目标。

#### Scenario: 旧式还盘

- **WHEN** 请求只包含 `discId` 与 `targetDriveId`，且光盘在光驱中
- **THEN** 目标解析为光盘原盘匣槽位
- **AND** 行为与改造前一致
