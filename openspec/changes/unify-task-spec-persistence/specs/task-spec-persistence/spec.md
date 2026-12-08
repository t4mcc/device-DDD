## ADDED Requirements

### Requirement: 任务表只保存一份任务参数

系统 SHALL 在 `task` 表用单一 `spec` JSON 列保存任务类型专属参数；任务表 MUST NOT 再保存 `disc_id`、`drive_id`、`magazine_id`、`device_id`、`logical_disc_id`、`target_*`、`file_ids`、`migrate_return_mode` 等按类型平铺的资源列。

#### Scenario: 保存刻录任务

- **WHEN** 保存一个 `BURN` 任务
- **THEN** 任务行只写入基础字段与 `spec`
- **AND** `spec` 包含 `type=BURN`、`discId`、`driveId`、`logicalDiscId`

#### Scenario: 保存无资源任务

- **WHEN** 保存 `HOME_DRUM` 或 `CLEAR_ROBOT_FAULT` 任务
- **THEN** `spec` 只包含 `type`
- **AND** 不写任何资源列

#### Scenario: 新增任务类型

- **WHEN** 新增一种 `TaskSpec`
- **THEN** 不需要为 `task` 表新增资源列
- **AND** 只需扩展规格与编解码

### Requirement: 任务规格 JSON 完整往返

系统 SHALL 对全部 17 种 `TaskSpec` 提供 `encode` 与 `decode`，保证保存后重新加载得到等价的领域规格。

#### Scenario: 刻录规格往返

- **WHEN** 保存并重新读取 `BurnSpec`
- **THEN** 光盘、光驱、逻辑盘字段与原值一致

#### Scenario: 放盘规格往返

- **WHEN** 保存并重新读取 `PlaceDiscSpec`
- **THEN** 光盘、光驱与目标列/层/盘匣位/盘位字段与原值一致
- **AND** 目标位置为空时仍能还原

#### Scenario: 清理规格往返

- **WHEN** 保存并重新读取 `CleanSpec`
- **THEN** 文件 ID 列表完整还原
- **AND** 兼容旧逗号分隔文件 ID 字符串

#### Scenario: 未知类型

- **WHEN** 读取到未知 `task_type` 或 `spec.type`
- **THEN** 系统拒绝还原并给出明确错误

### Requirement: 历史任务回填到 spec

系统 SHALL 在迁移中按 `task_type` 把旧资源列回填到 `spec`，并在回填完成后删除旧列。

#### Scenario: 回填刻录任务

- **WHEN** 迁移执行到旧 `BURN` 任务
- **THEN** `spec` 从旧 `disc_id`、`drive_id`、`logical_disc_id` 生成
- **AND** `type` 为 `BURN`

#### Scenario: 回填机械手移动任务

- **WHEN** 迁移执行到旧 `MOVE_ROBOT_ARM` 任务
- **THEN** `spec` 从旧 `target_layer`、`target_slot` 生成

#### Scenario: 无法映射的记录

- **WHEN** 旧任务缺少必要资源或类型未知
- **THEN** 回填结果允许为空或保持可诊断
- **AND** 迁移完成后可以查询 `spec IS NULL` 的记录

#### Scenario: 删除旧列

- **WHEN** 回填与读路径验证完成
- **THEN** 后续迁移删除旧资源/设备列
- **AND** `task` 表只保留基础字段与 `spec`

### Requirement: 任务查询返回规格视图

任务列表与详情 SHALL 返回 `spec` 视图（`type` 与参数键值），MUST NOT 返回任务级的光盘、光驱、设备、盘匣、逻辑盘、文件等拆散字段。

#### Scenario: 列表展示任务参数

- **WHEN** 查询任务列表
- **THEN** 每项包含 `spec.type` 与 `spec.params`
- **AND** 不包含任务级的 `discId`、`driveId`、`deviceId`

#### Scenario: 详情展示任务参数

- **WHEN** 查询任务详情
- **THEN** 返回任务基础字段与完整 `spec`
- **AND** 仍返回该任务的流程记录

#### Scenario: 参数缺失

- **WHEN** 历史任务的 `spec` 为空
- **THEN** 查询返回空参数视图
- **AND** 不导致列表或详情失败

### Requirement: 流程记录保持执行期资源事实

系统 SHALL 保持 `process` 的 disc/drive/device 字段不变，任务参数收敛 MUST NOT 删除流程执行期资源事实。

#### Scenario: 查询流程记录

- **WHEN** 查询任务详情或展开流程
- **THEN** 流程记录仍包含其执行期的光盘、光驱与设备
- **AND** 这些字段不来自 `task.spec`

### Requirement: 前端按任务参数展示

任务管理 UI SHALL 用任务参数替代任务级资源列，按 `spec.type` 与参数生成摘要和详情。

#### Scenario: 列表参数摘要

- **WHEN** 任务列表渲染
- **THEN** 显示任务参数摘要
- **AND** 不再显示任务级设备、光盘、光驱列

#### Scenario: 详情参数表

- **WHEN** 打开任务详情
- **THEN** 展示 `spec.type` 与全部参数键值
- **AND** 不同任务类型使用同一套键值展示

#### Scenario: 空参数

- **WHEN** `spec` 为空
- **THEN** UI 显示“无任务参数”
- **AND** 不影响任务详情其他字段
