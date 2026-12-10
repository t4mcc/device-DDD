## ADDED Requirements

### Requirement: 执行前持久化移盘流程

移动硬件动作开始前，系统 SHALL 创建并保存状态为 RUNNING 的移盘流程，流程规格记录光盘、设备、真实源位置与目标位置。

#### Scenario: 开始移盘

- **WHEN** 移盘任务开始执行
- **THEN** 先保存 RUNNING 流程
- **AND** 再执行机械手与光驱动作

#### Scenario: 同位置短路

- **WHEN** 源位置等于目标位置
- **THEN** 不创建流程
- **AND** 任务直接完成

### Requirement: 移盘成功收敛

移盘硬件步骤全部成功后，系统 SHALL 把流程置为 COMPLETED 并把任务置为成功。

#### Scenario: 槽位到槽位成功

- **WHEN** 光盘从源槽位移动到目标槽位且各步骤成功
- **THEN** 流程为 COMPLETED
- **AND** 任务为 SUCCESS
- **AND** 光盘当前位置更新为目标槽位

#### Scenario: 光驱到槽位成功

- **WHEN** 光盘从光驱移动到目标槽位且各步骤成功
- **THEN** 光驱释放、光盘位置更新为目标槽位

### Requirement: 移盘失败收敛且不自动重试

移盘任一步骤失败时，系统 SHALL 把流程置为 FAILED，并由任务终态策略把任务置为失败；MUST NOT 自动创建重试流程。

#### Scenario: 硬件步骤失败

- **WHEN** 移盘过程中某个设备动作返回失败
- **THEN** 流程为 FAILED
- **AND** 任务失败并返回失败原因
- **AND** 不再次执行移盘

#### Scenario: 已保存的部分进度保留

- **WHEN** 移盘在抓盘后失败
- **THEN** 领域服务已更新的光盘/盘匣/光驱状态保留
- **AND** 本次不再自动补偿或重放

### Requirement: 流程记录真实端点

移盘流程规格 SHALL 保存结构化的源位置与目标位置，支持槽位与光驱两种形态，并能被流程仓储编码/解码。

#### Scenario: 查询移盘流程

- **WHEN** 读取 MOVE 流程记录
- **THEN** `process.spec` 中包含源位置与目标位置的类型与引用
- **AND** 旧格式的字符串源/目标仍可兼容读取
