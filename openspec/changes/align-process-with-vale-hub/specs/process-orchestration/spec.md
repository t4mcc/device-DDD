## ADDED Requirements

### Requirement: 设备回执按任务类型路由到流程管理器

系统 SHALL 通过 `DeviceResultHandlerFactory` 按 `TaskType` 选择 `DeviceResultHandler`，再由对应 manager 根据 `taskId`/`processId` 定位流程实例。

#### Scenario: 刻录回执路由
- **WHEN** 设备返回刻录成功或失败回执
- **THEN** 工厂选择 `BurnProcessManager` 处理，并定位对应 `Burn` 流程

#### Scenario: 移盘回执路由
- **WHEN** 设备返回移盘成功或失败回执
- **THEN** 工厂选择对应任务的 manager，由 manager 定位 `Move` 流程

#### Scenario: 未知任务类型
- **WHEN** 回执对应的任务类型没有注册处理器
- **THEN** 系统拒绝该回执并记录错误

### Requirement: 刻录与扫描按阶段类拆分

系统 SHALL 将刻录拆分为启动、移盘、结果、归还、任务终结阶段；扫描拆分为启动、移盘、结果、归还、翻盘阶段。每个阶段类只负责自身业务动作。

#### Scenario: 刻录启动阶段
- **WHEN** 刻录任务开始
- **THEN** `BurnStartProcess` 校验任务、光盘、逻辑盘和目标光驱

#### Scenario: 扫描翻盘阶段
- **WHEN** 扫描需要翻面
- **THEN** `FlipProcess` 处理翻盘流程，不混入扫描结果逻辑

### Requirement: 移盘执行器统一处理位置换算与命令发布

系统 SHALL 由 `MoveProcessExecutor` 统一发布移盘命令，使用 `DevicePositionResolver` 把内部位置换算为设备协议位置，并把流程状态先持久化再发布命令。

#### Scenario: 发布移盘命令
- **WHEN** manager 请求启动一次移盘
- **THEN** executor 保存 `Move` 状态并发布包含源/目标设备位置的移动命令

#### Scenario: 命令发布失败
- **WHEN** 设备命令发布抛出异常
- **THEN** 系统保留流程状态并交由任务层记录技术错误

### Requirement: 任务终结职责独立

系统 SHALL 由 `BurnTaskFinalizer`、`ScanTaskFinalizer` 等终结组件统一处理任务成功、失败和人工处理，不把任务终态逻辑散落在阶段类中。

#### Scenario: 流程完成
- **WHEN** 业务流程完成
- **THEN** 终结组件更新任务终态并释放对应资源

#### Scenario: 流程需要人工处理
- **WHEN** 流程数据不一致或设备结果未知
- **THEN** 终结组件把任务标记为需要人工处理并记录原因
