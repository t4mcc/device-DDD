## ADDED Requirements

### Requirement: 任务列表绑定真实任务接口

任务管理页 SHALL 从 `/api/tasks` 读取任务数据，MUST NOT 再调用任务组/读模型接口。

#### Scenario: 加载任务列表

- **WHEN** 用户进入任务管理页
- **THEN** 页面请求任务列表并展示任务编码、类型、状态、设备、光盘、光驱与创建时间

#### Scenario: 无任务数据

- **WHEN** 接口返回空列表
- **THEN** 页面展示空态“暂无任务数据”，不展示错误

#### Scenario: 接口失败

- **WHEN** 任务列表请求失败
- **THEN** 页面保持可用并展示错误提示或重试入口

### Requirement: 状态与类型词表对齐后端枚举

任务页 SHALL 使用当前 `TaskStatus` 与 `TaskType` 的取值和中文标签，MUST NOT 再出现 `INIT`、`READY`、`COMPLETED`、`CLEANUP`、`DEVICE_CONFIG` 等旧值。

#### Scenario: 状态展示

- **WHEN** 任务状态为 `PENDING`、`RUNNING`、`SUCCESS`、`FAILED` 或 `CANCELLED`
- **THEN** 页面显示对应中文标签与颜色

#### Scenario: 类型展示

- **WHEN** 任务类型为当前枚举中的任意值
- **THEN** 页面显示对应中文标签
- **AND** 未识别值回退显示原始值

### Requirement: 任务筛选与分页

任务页 SHALL 支持按状态、类型筛选和分页查询，并将筛选条件传递给后端。

#### Scenario: 组合筛选

- **WHEN** 用户选择状态和类型后点击查询
- **THEN** 页面携带两个筛选条件重新请求第 1 页

#### Scenario: 重置筛选

- **WHEN** 用户点击重置
- **THEN** 状态与类型恢复为空
- **AND** 页面重新加载第 1 页

#### Scenario: 翻页

- **WHEN** 用户切换到下一页
- **THEN** 页面携带当前筛选条件请求对应页码
- **AND** 表格切换到新一页数据

### Requirement: 顶部统计来自汇总接口

任务页 SHALL 使用 `/api/tasks/summary` 展示总数、待调度、执行中、成功、失败与已取消数量。

#### Scenario: 展示汇总

- **WHEN** 页面加载
- **THEN** 统计卡展示后端返回的汇总值
- **AND** 不再从当前页数据推算统计

#### Scenario: 刷新统计

- **WHEN** 用户执行查询或翻页后返回列表
- **THEN** 汇总值保持为全局统计

### Requirement: 展开行展示流程记录

任务页 SHALL 在展开任务行时展示该任务的 `process` 流程记录，MUST NOT 展示虚构的“子任务”。

#### Scenario: 展开任务

- **WHEN** 用户展开一个任务行
- **THEN** 页面请求该任务的流程记录
- **AND** 展示流程类型、状态、光盘、光驱与设备

#### Scenario: 没有流程记录

- **WHEN** 任务没有关联流程
- **THEN** 展开区域展示“暂无流程记录”

### Requirement: 任务详情弹窗

任务详情弹窗 SHALL 通过任务详情接口加载任务字段与流程记录，并展示错误信息。

#### Scenario: 打开详情

- **WHEN** 用户点击任务详情
- **THEN** 弹窗展示任务编码、类型、状态、设备、光盘、光驱、逻辑盘、时间与流程列表

#### Scenario: 任务失败

- **WHEN** 任务带有 `errorCode` 或 `errorReason`
- **THEN** 详情弹窗展示错误码与失败原因

#### Scenario: 详情不存在

- **WHEN** 任务在打开详情前已被删除或不存在
- **THEN** 弹窗展示“任务不存在”并允许关闭

### Requirement: 移除任务组与旧读模型引用

前端 SHALL 删除任务组 API、`TaskGroup` 类型与页面中的旧读模型逻辑。

#### Scenario: 构建检查

- **WHEN** 执行前端类型检查
- **THEN** 不存在对 `getTaskGroup*`、`TaskGroup.ResTaskReadNode` 或旧任务状态类型的引用
