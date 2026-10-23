## ADDED Requirements

### Requirement: 单聚合原子动作由用例/actions 执行

系统 SHALL 对只涉及一个聚合的原子设备动作，由用例或流程 actions 调用聚合方法，并在同一处通过 `DeviceExecution` 端口发指令；不得为这类动作新增领域服务。

#### Scenario: 弹出盘匣

- **WHEN** 应用层执行弹出盘匣
- **THEN** 先调用 `DeviceExecution.openMagazine`，成功后调用 `Magazine.open`

#### Scenario: 关闭光驱

- **WHEN** 应用层执行关闭光驱抽片
- **THEN** 先调用 `DeviceExecution.retractTray`，成功后调用 `Drive.retractTray`

#### Scenario: 机械手取盘

- **WHEN** 应用层执行机械手取盘
- **THEN** 先调用 `DeviceExecution.pickDisc`，成功后调用 `Device.pickDisc`

#### Scenario: 不新增原子设备服务

- **WHEN** 检查领域服务
- **THEN** 不存在把单个原子动作统一包装的 `DeviceOperationService` 或等价服务

### Requirement: 跨聚合规则放在领域服务

系统 SHALL 将需要同时协调多个聚合的业务规则放入领域服务；领域服务可以依赖领域端口，但不得访问 Repository、发布事件或管理事务。

#### Scenario: 移盘/还盘

- **WHEN** 执行移盘或还盘
- **THEN** 使用 `DiscMoveService` 协调 Device、Magazine、Drive、Disc

#### Scenario: 领域服务边界

- **WHEN** 检查领域服务依赖
- **THEN** 不注入 Repository、EventBus 或事务管理器

### Requirement: 多领域服务由应用层串联

系统 SHALL 由应用层用例或 Process Manager 串联多个领域服务与原子动作；应用层负责加载聚合、事务边界、权限、追踪、幂等键、事件发布和终态收敛。

#### Scenario: 刻录流程

- **WHEN** 执行刻录任务
- **THEN** 应用层按“移盘 → 刻录 → 还盘”串联，而不是在领域服务里互相调用

#### Scenario: 应用层职责

- **WHEN** 检查用例/actions
- **THEN** 可以看到加载聚合、端口调用、聚合更新、事件发布等编排职责

### Requirement: 审计并修正越界调用

系统 SHALL 审计现有 `DeviceExecution` 调用：单聚合原子动作保留在用例/actions；跨聚合规则收敛到领域服务；领域服务越界访问仓储/事件/事务时移回应用层。

#### Scenario: 原子调用审计

- **WHEN** 审计手动设备用例
- **THEN** 每个用例只协调一个聚合与端口，不出现跨聚合规则

#### Scenario: 流程 actions 审计

- **WHEN** 审计 MOVE/BURN/SCAN/MIGRATE actions
- **THEN** 原子步骤保持“端口成功 → 聚合方法”，跨聚合步骤调用领域服务

### Requirement: 不改变现有行为

系统 SHALL 保持设备动作顺序、HTTP API、领域事件、流程状态机、数据库和前端协议不变。

#### Scenario: 手动接口

- **WHEN** 调用 `/api/devices/*`
- **THEN** 响应结构和硬件成功/失败语义不变

#### Scenario: 任务流程

- **WHEN** 运行四类任务
- **THEN** 动作顺序和事件类型不变
