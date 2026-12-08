## ADDED Requirements

### Requirement: 任务列表从任务表读取

系统 SHALL 提供任务列表查询接口，直接读取 `task` 表并返回任务编码、类型、状态、设备、光盘、光驱、逻辑盘、错误信息与时间字段。

#### Scenario: 查询任务列表

- **WHEN** 客户端请求任务列表且不传筛选条件
- **THEN** 系统按创建时间倒序返回分页任务
- **AND** 每项包含 `taskCode`、`taskType`、`status`、资源 ID 与时间字段

#### Scenario: 按状态筛选

- **WHEN** 客户端传入合法的 `TaskStatus`
- **THEN** 系统只返回该状态的任务

#### Scenario: 按类型筛选

- **WHEN** 客户端传入合法的 `TaskType`
- **THEN** 系统只返回该类型的任务

#### Scenario: 非法枚举

- **WHEN** 客户端传入不存在的状态或类型
- **THEN** 系统拒绝查询并返回明确错误

### Requirement: 任务列表分页与排序

系统 SHALL 对任务列表强制分页，默认每页 20 条、最大 100 条，并固定按 `create_time` 倒序、`id` 倒序排序。

#### Scenario: 默认分页

- **WHEN** 客户端未传 `page` 或 `size`
- **THEN** 系统返回第 1 页、每页 20 条

#### Scenario: 超出分页范围

- **WHEN** 客户端传入 `page < 1` 或 `size < 1` 或 `size > 100`
- **THEN** 系统拒绝查询或回退到合法默认值

#### Scenario: 分页结果

- **WHEN** 查询结果超过一页
- **THEN** 响应包含 `items`、`total`、`page`、`size`

### Requirement: 任务状态汇总

系统 SHALL 提供任务汇总接口，返回总数以及 `PENDING`、`RUNNING`、`SUCCESS`、`FAILED`、`CANCELLED` 各状态数量。

#### Scenario: 汇总统计

- **WHEN** 客户端请求任务汇总
- **THEN** 系统返回各状态计数与总数
- **AND** 计数不受当前列表筛选条件影响

#### Scenario: 空任务表

- **WHEN** 任务表没有记录
- **THEN** 汇总返回全部为 0

### Requirement: 任务详情组合流程记录

系统 SHALL 提供任务详情接口，返回任务字段与该任务关联的全部 `process` 流程记录。

#### Scenario: 查询任务详情

- **WHEN** 客户端请求存在的任务 ID
- **THEN** 返回 `task` 与 `processes`
- **AND** 流程按创建顺序返回

#### Scenario: 任务不存在

- **WHEN** 客户端请求不存在的任务 ID
- **THEN** 系统返回明确的“任务不存在”错误

### Requirement: 查询接口保持只读

任务查询接口 MUST NOT 修改任务、流程或设备状态，MUST NOT 触发任务调度。

#### Scenario: 查询不产生副作用

- **WHEN** 客户端连续查询任务列表、汇总或详情
- **THEN** 任务状态与流程记录保持不变
- **AND** 不产生新的任务或流程
