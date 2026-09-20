## Why

当前代码库的领域模型与UML事件风暴设计存在显著差异，导致架构不一致和维护困难。主要问题包括：
1. **聚合分裂**：Burn/Scan/Migrate作为独立聚合，而UML设计要求统一的Task聚合
2. **缺少策略模式**：资源分配逻辑硬编码，不支持显式分配和自发现两种策略
3. **流程编排不匹配**：当前使用Process Manager模式，而UML设计要求Saga编排
4. **缺少补偿机制**：没有实现失败时的补偿和重试策略

## What Changes

- **统一Task聚合**：将Burn/Scan/Migrate合并为统一的Task聚合，支持多种任务类型
- **实现策略模式**：引入ResourceAllocationStrategy接口，支持ManualAssignStrategy和AutoDiscoveryStrategy
- **Saga编排模式**：用Saga替代Process Manager，支持更灵活的流程编排和补偿
- **补偿机制**：实现CompensationRegistry，支持失败时的自动补偿和重试
- **事件标准化**：统一事件命名和结构，支持Started/Completed/Failed事件模式

## Capabilities

### New Capabilities
- `task-aggregate`: 统一任务聚合，支持Burn/Scan/Migrate任务类型
- `resource-allocation-strategy`: 资源分配策略模式，支持显式分配和自发现
- `saga-orchestration`: Saga编排模式，替代Process Manager
- `compensation-mechanism`: 失败补偿和重试机制

### Modified Capabilities
- `device-execution`: 设备执行端口适配新的Saga编排模式
- `event-handling`: 事件处理机制适配新的事件结构

## Impact

- **领域层**：需要重构Task聚合，添加策略接口和Saga接口
- **用例层**：需要重写Process Manager为Saga实现
- **基础设施层**：需要更新适配器以支持新的资源分配策略
- **触发层**：需要更新API以支持新的命令结构
- **数据库**：可能需要添加新的表或修改现有表结构
- **测试**：需要更新所有相关测试以适配新的架构