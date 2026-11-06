## ADDED Requirements

### Requirement: 逻辑盘封盘后触发刻录编排

系统 SHALL 在逻辑盘进入 `FULL` 且封盘事件提交后启动刻录编排。编排 SHALL 先选择物理光盘和光驱，再通过现有 `CreateTaskUseCase` 创建 `BURN` 任务；不得绕过 `TaskScheduler` 或 `TaskExecutor` 直接调用硬件。

#### Scenario: 封盘后选择资源并创建任务
- **WHEN** 一个 `FULL` 逻辑盘尚未绑定物理光盘或刻录任务
- **THEN** 系统选择一张可用物理光盘和同一设备上的空闲光驱，绑定二者并创建携带 `logicalDiscId` 的 `BURN` 任务

#### Scenario: 已有刻录任务
- **WHEN** 同一逻辑盘已经存在有效的 `BURN` 任务
- **THEN** 系统不重复创建任务，只同步任务状态

#### Scenario: 资源不足
- **WHEN** 没有可用物理光盘或没有同设备空闲光驱
- **THEN** 逻辑盘保持 `FULL`，文件不被丢弃，系统等待下一次兜底巡检或资源恢复后重试

### Requirement: 逻辑盘与物理光盘必须一对一绑定

系统 SHALL 保证一个逻辑盘最多绑定一张物理光盘，一张物理光盘最多绑定一个逻辑盘。只有状态为 `IN_LIBRARY` 且未被其他逻辑盘绑定的光盘可以作为候选。绑定 MUST 与逻辑盘状态变更、`BURN` 任务创建保持一致；任一步失败时不得留下半绑定状态。

#### Scenario: 正常绑定
- **WHEN** 选中一张未绑定的可用光盘
- **THEN** 系统建立唯一绑定，并将该光盘从后续选盘候选中排除

#### Scenario: 同一物理光盘被重复选择
- **WHEN** 两个逻辑盘并发选中同一张物理光盘
- **THEN** 只有一个逻辑盘绑定成功，另一个保持 `FULL` 并重新选盘

#### Scenario: 任务创建失败
- **WHEN** 绑定后创建 `BURN` 任务失败
- **THEN** 系统回滚本次绑定和逻辑盘状态，逻辑盘仍为 `FULL`，不产生不完整任务

### Requirement: 刻录任务携带逻辑盘标识

系统 SHALL 让自动逻辑盘刻录产生的 `BURN` 任务携带 `logicalDiscId`，并让 BURN 流程可读取逻辑盘文件清单。原有不携带 `logicalDiscId` 的手工 `BURN` 任务 MUST 保持兼容。

#### Scenario: 自动刻录任务
- **WHEN** 编排器为逻辑盘创建 BURN 任务
- **THEN** `BurnSpec`、BURN 创建事件和流程上下文均包含该 `logicalDiscId`

#### Scenario: 手工刻录任务
- **WHEN** 页面或客户端创建不传 `logicalDiscId` 的 BURN 任务
- **THEN** 系统按原有光盘/光驱刻录流程执行，不要求逻辑盘

#### Scenario: 刻录开始时读取逻辑盘
- **WHEN** BURN 流程进入执行阶段且任务带有 `logicalDiscId`
- **THEN** 系统向硬件适配器提供该逻辑盘的文件清单或可读取的清单引用

### Requirement: 逻辑盘状态随刻录任务收敛

系统 SHALL 在 BURN 任务创建后把逻辑盘标记为 `BURNING`，在任务成功后标记为 `BURNED`，在任务失败或取消后标记为 `BURN_FAILED`。`BURNED` 和 `BURN_FAILED` 的逻辑盘 MUST NOT 再接收新文件。

#### Scenario: 刻录成功
- **WHEN** 收到对应 BURN 任务的完成事件
- **THEN** 逻辑盘标记为 `BURNED`，保留最终任务和物理光盘绑定信息

#### Scenario: 刻录失败
- **WHEN** 收到对应 BURN 任务的失败事件
- **THEN** 逻辑盘标记为 `BURN_FAILED`，记录错误码和原因，等待人工处理或后续变更提供重试入口

#### Scenario: 任务取消
- **WHEN** 对应的 BURN 任务被取消
- **THEN** 逻辑盘标记为 `BURN_FAILED`，不自动再次刻录

### Requirement: 逻辑盘刻录编排可恢复且幂等

系统 SHALL 通过兜底巡检重新发现处于 `FULL` 但未绑定任务、或 `BURNING` 但任务已终态的逻辑盘，并安全推进其状态。重复的封盘事件、MQ 重投和多次巡检 MUST NOT 创建重复的 `BURN` 任务或重复增加文件。

#### Scenario: 服务重启后恢复
- **WHEN** 服务重启时存在 `FULL` 逻辑盘和可用资源
- **THEN** 系统重新执行选盘和任务创建，且不会为已有有效 BURN 任务的逻辑盘重复创建任务

#### Scenario: 刻录完成后重启
- **WHEN** 服务重启时 BURN 任务已经成功，但逻辑盘仍为 `BURNING`
- **THEN** 系统根据任务终态将逻辑盘收敛为 `BURNED`

#### Scenario: 重复巡检
- **WHEN** 兜底巡检多次扫描同一个逻辑盘
- **THEN** 系统保持幂等，不产生重复绑定或重复任务

### Requirement: 逻辑盘状态可查询

系统 SHALL 提供逻辑盘只读查询接口，返回逻辑盘状态、容量、已用容量、文件数量、绑定光盘和刻录任务信息。查询接口 MUST NOT 改变逻辑盘状态或触发刻录。

#### Scenario: 查询单个逻辑盘
- **WHEN** 客户端按 logicalDiscId 查询逻辑盘
- **THEN** 系统返回该逻辑盘的当前状态、容量、已用容量及绑定/任务信息

#### Scenario: 查询逻辑盘列表
- **WHEN** 客户端按状态查询逻辑盘列表
- **THEN** 系统返回匹配状态的逻辑盘摘要，不修改任何数据