## ADDED Requirements

### Requirement: 物理光盘只维护结构、位置与朝上盘面

系统 SHALL 让 `Disc` 聚合只维护光盘身份、编码、序列号、所属设备、型号、归属位置、当前位置和朝上盘面；`Disc` MUST NOT 再保存 `usedCapacity`、`status` 或 `disabled` 等盘面级字段。

#### Scenario: 入库登记光盘

- **WHEN** 系统创建一张光盘
- **THEN** 朝上盘面默认为 `A`
- **AND** 当前位置与归属位置一致

#### Scenario: 还原光盘

- **WHEN** 从持久化记录还原光盘
- **THEN** 型号、朝上盘面与当前位置被保留
- **AND** 不读取任何盘面容量或状态字段

#### Scenario: 移动光盘

- **WHEN** 光盘在盘匣、光驱和机械手之间移动
- **THEN** 只更新 `Disc.currentLocation`
- **AND** 不改变型号、序列号或朝上盘面

### Requirement: 盘面聚合独立维护容量与生命周期

系统 SHALL 提供独立的 `DiscSide` 聚合，持有 `discSideId`、`discId`、`side`、`capacity`、`usableCapacity`、`usedCapacity`、`status` 与 `disabled`；每张光盘的每个盘面 MUST 独立维护自己的容量与状态。

#### Scenario: 创建盘面

- **WHEN** 为型号创建盘面
- **THEN** 盘面容量与可写容量由型号的单面容量推导
- **AND** 初始状态为 `UNUSED`，已用容量为 0

#### Scenario: 双面盘

- **WHEN** 光盘型号为双面型号
- **THEN** 系统可以分别创建 A 面和 B 面
- **AND** A 面的写入和封盘不影响 B 面状态

#### Scenario: 禁用盘面

- **WHEN** 禁用某个盘面
- **THEN** 只有该盘面禁止参与新任务
- **AND** 同一光盘的另一面仍可按自身状态使用

### Requirement: 盘面状态迁移受控

系统 SHALL 在 `DiscSide` 内约束状态迁移：`UNUSED` 可进入 `WRITING`/`FULL`/`CLOSED`/`ABNORMAL`，`WRITING` 可进入 `FULL`/`CLOSED`/`ABNORMAL`，`FULL` 可进入 `CLOSED`/`ABNORMAL`，`CLOSED` 只能进入 `ABNORMAL`，`ABNORMAL` 可复位为 `UNUSED`。

#### Scenario: 写满盘面

- **WHEN** 盘面已用容量达到可写容量
- **THEN** 状态自动变为 `FULL`

#### Scenario: 封盘

- **WHEN** 对写入完成的盘面执行封盘
- **THEN** 状态变为 `CLOSED`
- **AND** 该面不能再写入

#### Scenario: 非法迁移

- **WHEN** 尝试把 `CLOSED` 盘面直接迁移为 `WRITING`
- **THEN** 系统拒绝迁移并抛出领域异常

#### Scenario: 异常复位

- **WHEN** 维护人员处理完 `ABNORMAL` 盘面
- **THEN** 盘面可以复位为 `UNUSED`

### Requirement: 型号定义盘面数量与单面容量

系统 SHALL 让 `DiscModel` 提供盘面数量、单面标称容量、单面可写容量和盘面清单；单面型号 MUST 只允许 A 面，双面型号 MUST 提供 A、B 两面。

#### Scenario: 单面型号

- **WHEN** 确认单面型号
- **THEN** 光盘朝上盘面固定为 `A`
- **AND** 只能创建 A 面

#### Scenario: 双面型号

- **WHEN** 确认双面型号
- **THEN** 系统允许创建 A、B 两个盘面

#### Scenario: 型号盘面数变化

- **WHEN** 光盘已确认双面型号后尝试改成单面型号
- **THEN** 系统拒绝该变更

### Requirement: 型号确认与扫描创建盘面

系统 SHALL 在人工确认型号或扫描发现型号后，按型号创建缺失的盘面；盘面创建 MUST 幂等，已存在盘面不得被重建或覆盖已用容量。

#### Scenario: 人工确认型号

- **WHEN** 操作员确认光盘型号
- **THEN** 系统为缺失盘面创建 `DiscSide`
- **AND** 已有盘面保持原容量与已用容量

#### Scenario: 扫描发现型号

- **WHEN** 扫描结果首次带回光盘型号
- **THEN** 系统确认型号并创建对应盘面
- **AND** 将扫描状态应用到当前朝上盘面

#### Scenario: 扫描更新已有盘面

- **WHEN** 扫描结果只带回介质状态
- **THEN** 只更新当前朝上盘面的状态
- **AND** 不改变另一面状态

### Requirement: 刻录按盘面选择与记账

系统 SHALL 使用 `DiscSideTarget` 表达“物理光盘 + 具体盘面”，容量、剩余空间、可写性和写入记账 MUST 来自 `DiscSide`；刻录选盘 MUST 以当前朝上盘面为准。

#### Scenario: 选择可写盘面

- **WHEN** 逻辑盘需要分配物理光盘
- **THEN** 系统只选择当前朝上盘面可写且剩余容量足够的 `DiscSideTarget`

#### Scenario: 写入记账

- **WHEN** 刻录完成
- **THEN** 写入字节记到所选盘面
- **AND** 盘面按容量规则进入 `FULL` 或 `CLOSED`

#### Scenario: 朝上盘面容量不足

- **WHEN** 当前朝上盘面剩余容量不足
- **THEN** 系统不选择该光盘
- **AND** 不自动翻盘或改用另一面

### Requirement: 单表持久化与历史数据回填

系统 SHALL 使用 `disc_side` 表保存盘面，并以 `(disc_id, side)` 唯一；现有光盘数据 SHALL 回填为一个 A 面记录，旧盘面字段在兼容期内保留但不再由 `DiscPO` 读写。

#### Scenario: 保存盘面

- **WHEN** 保存 A 面或 B 面
- **THEN** 记录写入 `disc_side`
- **AND** 同一光盘同一盘面不会重复

#### Scenario: 历史光盘回填

- **WHEN** 执行数据库迁移
- **THEN** 已有型号的光盘生成 A 面记录
- **AND** 旧已用容量、禁用状态与生命周期按映射写入盘面

#### Scenario: 旧字段兼容

- **WHEN** 读取旧光盘记录
- **THEN** `Disc` 只读取物理字段
- **AND** 盘面数据从 `disc_side` 读取

### Requirement: 查询与展示按盘面读取

系统 SHALL 在光盘查询结果中提供朝上盘面与盘面列表；容量、已用容量、状态和禁用状态 MUST 从 `DiscSide` 读取。

#### Scenario: 查询光盘详情

- **WHEN** 查询一张双面光盘
- **THEN** 返回朝上盘面和 A/B 两个盘面的容量、状态与禁用信息
- **AND** 顶层不再用单一状态代表整张光盘

#### Scenario: 查询单面光盘

- **WHEN** 查询一张单面光盘
- **THEN** 只返回 A 面信息
- **AND** 朝上盘面为 A
