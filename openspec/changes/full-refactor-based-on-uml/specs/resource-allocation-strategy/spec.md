## ADDED Requirements

### Requirement: Resource Allocation Strategy Interface
系统 SHALL 提供ResourceAllocationStrategy接口，支持策略模式进行资源分配。

#### Scenario: Strategy pattern usage
- **WHEN** Task需要分配资源
- **THEN** 系统根据策略接口选择具体的分配策略

### Requirement: Manual Assign Strategy
系统 SHALL 实现ManualAssignStrategy，支持显式指定光盘ID和光驱ID。

#### Scenario: Manual allocation with disc and drive
- **WHEN** 操作员指定光盘ID和光驱ID
- **THEN** 系统使用ManualAssignStrategy分配指定的资源

#### Scenario: Manual allocation with disc only
- **WHEN** 操作员仅指定光盘ID
- **THEN** 系统使用ManualAssignStrategy分配指定的光盘和任意空闲光驱

#### Scenario: Manual allocation with drive only
- **WHEN** 操作员仅指定光驱ID
- **THEN** 系统使用ManualAssignStrategy分配任意空白盘和指定的光驱

### Requirement: Auto Discovery Strategy
系统 SHALL 实现AutoDiscoveryStrategy，支持自动发现空白盘和空闲驱。

#### Scenario: Auto discovery
- **WHEN** 操作员不指定具体资源
- **THEN** 系统使用AutoDiscoveryStrategy扫描空白盘和空闲驱

#### Scenario: No available resources
- **WHEN** AutoDiscoveryStrategy未找到可用资源
- **THEN** 系统返回ResourceAllocationFailed事件

### Requirement: Strategy Factory
系统 SHALL 提供StrategyFactory，根据分配命令选择合适的策略。

#### Scenario: Strategy selection
- **WHEN** 收到资源分配命令
- **THEN** StrategyFactory根据命令参数选择ManualAssignStrategy或AutoDiscoveryStrategy

#### Scenario: Invalid strategy
- **WHEN** StrategyFactory无法确定策略
- **THEN** 系统使用默认策略（AutoDiscoveryStrategy）