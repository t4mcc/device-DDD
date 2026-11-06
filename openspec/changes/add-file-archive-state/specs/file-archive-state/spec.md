## ADDED Requirements

### Requirement: 文件作为聚合管理归档状态

系统 SHALL 用 `File` 聚合记录文件标识、所属逻辑盘、大小、路径、文件块清单，以及 `online`（对象存储在线副本）和 `archived`（已归档到光盘）两个布尔状态。`File` MUST NOT 记录进行中的任务状态，进行中状态由任务管理。

#### Scenario: 文件只有在线副本
- **WHEN** 文件已写入对象存储但尚未刻录到光盘
- **THEN** `archived=false` 且 `online=true`

#### Scenario: 文件具备双副本
- **WHEN** 文件已刻录到光盘且对象存储副本仍保留
- **THEN** `archived=true` 且 `online=true`

#### Scenario: 文件仅剩光盘副本
- **WHEN** 文件已刻录到光盘且对象存储副本被清理
- **THEN** `archived=true` 且 `online=false`

### Requirement: 禁止非法状态

系统 SHALL 保证文件不会处于 `archived=false` 且 `online=false` 的状态。任何可能导致该状态的操作 MUST 被拒绝或按照状态矩阵规避。

#### Scenario: 拒绝同时丢失两份副本
- **WHEN** 某个操作会导致 `online` 与 `archived` 同时变为 `false`
- **THEN** 系统拒绝该操作或阻止状态迁移，并记录失败原因

### Requirement: 刻录成功将文件标记为已归档

系统 SHALL 在 `BURN` 任务成功后，把该逻辑盘对应文件的 `archived` 置为 `true`。刻录失败或取消 MUST NOT 修改文件状态。

#### Scenario: 刻录成功
- **WHEN** 携带逻辑盘信息的 `BURN` 任务完成成功
- **THEN** 该逻辑盘所有文件的 `archived` 变为 `true`

#### Scenario: 刻录失败
- **WHEN** `BURN` 任务失败
- **THEN** 文件 `archived` 保持原值，不改变 `online`

### Requirement: 清理成功移除在线副本

系统 SHALL 提供 `CLEAN` 任务，负责删除对象存储中的文件副本。`CLEAN` 任务成功后将对应文件的 `online` 置为 `false`。

#### Scenario: 清理成功
- **WHEN** `CLEAN` 任务成功且文件 `archived=true`
- **THEN** 文件 `online` 变为 `false`

#### Scenario: 清理尚未归档的文件
- **WHEN** `CLEAN` 任务目标是 `archived=false` 的文件
- **THEN** 系统拒绝清理或阻止状态迁移，避免产生 `false,false`

### Requirement: 回迁成功恢复在线副本

系统 SHALL 在 `MIGRATE`（回迁）任务成功后，把对应文件的 `online` 置为 `true`。

#### Scenario: 回迁成功
- **WHEN** `MIGRATE` 任务成功完成
- **THEN** 文件 `online` 变为 `true`，`archived` 保持不变

### Requirement: 任务失败不改变文件状态

系统 SHALL 只在任务成功完成后更新文件状态；任务失败、取消或进行中 MUST NOT 修改 `online` 或 `archived`。

#### Scenario: 清理失败
- **WHEN** `CLEAN` 任务失败或取消
- **THEN** 文件 `online` 保持原值

#### Scenario: 回迁失败
- **WHEN** `MIGRATE` 任务失败或取消
- **THEN** 文件 `online` 保持原值

### Requirement: 文件状态可查询

系统 SHALL 提供文件状态的只读查询，返回 `fileId`、`logicalDiscId`、`online`、`archived` 等信息。查询 MUST NOT 改变状态或触发任务。

#### Scenario: 查询文件状态
- **WHEN** 客户端按 `fileId` 查询
- **THEN** 系统返回该文件的 `online` 和 `archived` 状态
