## ADDED Requirements

### Requirement: 流程表只保存一份流程参数

系统 SHALL 在 `process` 表用单一 `spec` JSON 列保存 Burn/Scan/Move/Fetch/Flip 的类型专属参数；流程表 MUST NOT 再保存 `disc_id`、`drive_id`、`logical_disc_id`、`device_id`、`source_location`、`target_location`、`side` 等按类型平铺的资源列。

#### Scenario: 保存刻录流程

- **WHEN** 保存一个 `BURN` 流程
- **THEN** 流程行只写入核心字段与 `spec`
- **AND** `spec` 包含 `type=BURN`、`discId`、`driveId`、`logicalDiscId`

#### Scenario: 保存移盘流程

- **WHEN** 保存一个 `MOVE` 流程
- **THEN** `spec` 包含光盘、设备、源位置与目标位置

#### Scenario: 新增流程类型

- **WHEN** 新增一种 `ProcessSpec`
- **THEN** 不需要为 `process` 新增资源列
- **AND** 只需扩展规格与编解码

### Requirement: 流程规格 JSON 完整往返

系统 SHALL 对 `BurnProcessSpec`、`ScanProcessSpec`、`MoveProcessSpec`、`FetchProcessSpec`、`FlipProcessSpec` 提供 `encode` 与 `decode`，保存后重新加载得到等价规格。

#### Scenario: 刻录流程往返

- **WHEN** 保存并重新读取 `BurnProcessSpec`
- **THEN** 光盘、光驱、逻辑盘字段与原值一致

#### Scenario: 移盘流程往返

- **WHEN** 保存并重新读取 `MoveProcessSpec`
- **THEN** 光盘、设备、源/目标位置与原值一致
- **AND** 位置为空时仍能还原

#### Scenario: 翻盘流程往返

- **WHEN** 保存并重新读取 `FlipProcessSpec`
- **THEN** 光盘与盘面字段与原值一致

#### Scenario: 未知流程类型

- **WHEN** 读取到未知 `process_type` 或 `spec.type`
- **THEN** 系统拒绝还原并给出明确错误

### Requirement: 历史流程回填到 spec

系统 SHALL 在迁移中按 `process_type` 把旧资源列回填到 `spec`，并在验证后删除旧列。

#### Scenario: 回填刻录流程

- **WHEN** 迁移执行到旧 `BURN` 流程
- **THEN** `spec` 从 `disc_id`、`drive_id`、`logical_disc_id` 生成
- **AND** `type` 为 `BURN`

#### Scenario: 回填移盘流程

- **WHEN** 迁移执行到旧 `MOVE` 流程
- **THEN** `spec` 从 `disc_id`、`device_id`、`source_location`、`target_location` 生成

#### Scenario: 无法映射的记录

- **WHEN** 旧流程缺少必要字段
- **THEN** 回填结果保持可诊断
- **AND** 迁移完成后可查询 `spec IS NULL` 的记录

#### Scenario: 删除旧列

- **WHEN** 回填与读路径验证完成
- **THEN** 后续迁移删除旧资源/位置列
- **AND** 流程表只保留核心字段与 `spec`

### Requirement: 流程查询返回规格视图

流程查询 SHALL 返回 `spec` 视图（`type` 与参数键值），MUST NOT 返回流程级的光盘、光驱、逻辑盘、设备、位置字段。

#### Scenario: 按任务查询流程

- **WHEN** 查询某任务的流程记录
- **THEN** 每条记录包含 `processId`、`taskId`、`processType`、`status` 与 `spec`
- **AND** 不包含流程级资源 ID

#### Scenario: 空参数

- **WHEN** 历史流程的 `spec` 为空
- **THEN** 查询返回空参数视图
- **AND** 不影响任务详情

### Requirement: 任务界面展示流程参数

任务列表展开行与任务详情 SHALL 展示流程参数摘要或键值，MUST NOT 展示流程级光盘/光驱/设备列。

#### Scenario: 展开任务流程

- **WHEN** 用户展开任务行
- **THEN** 流程表展示流程ID、类型、状态与流程参数
- **AND** 不再展示资源 ID 列

#### Scenario: 任务详情流程表

- **WHEN** 打开任务详情
- **THEN** 流程表展示流程参数
- **AND** 空参数显示“无流程参数”

### Requirement: 流程聚合语义不变

流程 spec 持久化收敛 MUST NOT 改变流程聚合、manager、executor、handler 或流程状态迁移。

#### Scenario: 流程状态

- **WHEN** 流程完成、失败、转人工或取消
- **THEN** 状态迁移规则与当前实现一致

#### Scenario: 流程查询索引

- **WHEN** 按任务、类型、状态查询流程
- **THEN** 仍按 `task_id`、`process_type`、`status` 使用原有查询条件与索引
