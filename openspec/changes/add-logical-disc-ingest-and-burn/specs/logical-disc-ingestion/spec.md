## ADDED Requirements

### Requirement: 系统从 MQ 接收待刻录文件消息

系统 SHALL 通过外部 MQ 接收文件消息，并将消息转换为逻辑盘入盘命令。每条消息 MUST 包含 `fileId`、`fileSize`、`filePath` 和按顺序排列的文件块列表；每个文件块 MUST 包含 `chunkId`、`chunkSize`、`chunkPath`。

#### Scenario: 接收合法文件消息
- **WHEN** MQ 投递一条包含非空 `fileId`、正数 `fileSize`、非空 `filePath` 和至少一个文件块的消息
- **THEN** 系统接受该消息并进入文件入盘流程

#### Scenario: 缺少文件块
- **WHEN** 消息的文件块列表为空或缺少必需字段
- **THEN** 系统拒绝该消息，不创建逻辑盘文件记录，并记录可重试或死信信息

### Requirement: 文件消息必须通过完整性与幂等校验

系统 SHALL 在写入逻辑盘前校验文件块：`chunkId` 非空且在同一文件内唯一、`chunkSize` 为正数、`chunkPath` 非空，并且所有 `chunkSize` 之和 MUST 等于 `fileSize`。系统 SHALL 以 `fileId` 作为文件级幂等键。

#### Scenario: 文件块大小与文件大小一致
- **WHEN** 文件块大小之和等于 `fileSize`
- **THEN** 系统允许该文件进入容量判断和落盘流程

#### Scenario: 文件块大小不一致
- **WHEN** 文件块大小之和与 `fileSize` 不一致
- **THEN** 系统拒绝该消息，逻辑盘容量和文件清单保持不变

#### Scenario: 重复投递同一文件
- **WHEN** MQ 重投一个已成功处理的 `fileId`，且消息内容与原消息一致
- **THEN** 系统直接确认该消息，不重复增加文件或已用容量

#### Scenario: 同一 fileId 内容冲突
- **WHEN** 同一 `fileId` 再次到达，但 `fileSize`、`filePath` 或文件块列表与原记录不同
- **THEN** 系统拒绝该消息并记录冲突，不覆盖原文件记录

### Requirement: 逻辑盘按容量聚合文件

系统 SHALL 将文件顺序装入当前 `OPEN` 状态的逻辑盘。逻辑盘容量 MUST 小于其对应物理光盘容量，默认按物理容量的 80% 计算并支持配置。逻辑盘已用容量 MUST 等于已装入文件大小之和，且 MUST NOT 超过逻辑盘容量。

#### Scenario: 文件可以装入当前逻辑盘
- **WHEN** `usedBytes + fileSize <= capacityBytes`
- **THEN** 系统将文件及其文件块写入当前逻辑盘，并增加 `usedBytes`

#### Scenario: 文件装入后逻辑盘刚好满
- **WHEN** 文件成功写入后 `usedBytes` 等于 `capacityBytes`
- **THEN** 系统立即将逻辑盘标记为 `FULL` 并触发封盘事件

#### Scenario: 下一个文件装不下
- **WHEN** 当前逻辑盘剩余容量不足以容纳下一个文件
- **THEN** 系统先封存当前逻辑盘，再为文件创建新的 `OPEN` 逻辑盘并写入

#### Scenario: 单个文件超过逻辑盘容量
- **WHEN** `fileSize > capacityBytes`
- **THEN** 系统拒绝该文件，记录失败原因，不创建容量溢出的逻辑盘

### Requirement: 逻辑盘封盘后不再接收文件

系统 SHALL 在逻辑盘进入 `FULL` 后停止向其追加文件，并保证封盘事件只发布一次。封盘后的逻辑盘 MUST 保留完整文件清单、文件块清单、容量和已用容量，供刻录流程读取。

#### Scenario: 尝试向已封盘逻辑盘追加文件
- **WHEN** 文件到达时当前逻辑盘已经是 `FULL`、`BURNING`、`BURNED` 或 `BURN_FAILED`
- **THEN** 系统不再向该逻辑盘写入文件，并按容量规则选择或创建新的 `OPEN` 逻辑盘

#### Scenario: 重复封盘
- **WHEN** 同一个逻辑盘因重复消息或重试再次满足封盘条件
- **THEN** 系统保持原状态，不重复发布封盘事件

### Requirement: 逻辑盘数据可持久化并可查询

系统 SHALL 持久化逻辑盘及其文件、文件块元数据。逻辑盘 MUST 记录 `logicalDiscId`、`capacityBytes`、`usedBytes`、状态和创建/更新时间；文件 MUST 记录所属逻辑盘、`fileId`、`fileSize`、`filePath` 和顺序；文件块 MUST 记录所属文件、`chunkId`、`chunkSize`、`chunkPath` 和顺序。

#### Scenario: 持久化文件元数据
- **WHEN** 文件通过校验并写入逻辑盘
- **THEN** 系统在同一事务中保存逻辑盘容量变更、文件记录和文件块记录

#### Scenario: 事务失败
- **WHEN** 保存逻辑盘、文件或文件块任一步骤失败
- **THEN** 系统不改变逻辑盘已用容量，也不留下部分文件记录
