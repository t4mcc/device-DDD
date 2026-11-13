# Proposal

## Why

文件入盘目前只查找一个 OPEN 逻辑盘，并按块顺序向后创建新盘，无法在同一策略下的多个 OPEN 盘之间选择空间利用更合适的盘。需要按桶路由到策略后，以该策略的候选盘剩余容量决定优先级，并明确整文件可否放入单盘以及跨盘处理方式。

## What Changes

- 按消息中的桶名称解析桶和绑定策略，再取得该策略下所有可写的 OPEN 逻辑盘。
- 候选逻辑盘按剩余容量从大到小尝试；整文件可放入时分配为单盘文件，否则才进入跨盘分配。
- 保留文件块不可拆分、64KB 对齐占用和事务内持久化规则；移除单个文件最多使用三张逻辑盘的限制。
- 明确应用层负责桶/策略解析、仓储查询、锁定、创建和持久化；领域服务负责容量决策、分配地址及跨盘业务规则。

## Capabilities

### New Capabilities
- `logical-disc-allocation`: 按桶策略选择 OPEN 逻辑盘，并将文件块分配为单盘或跨盘文件。

### Modified Capabilities
- None.

## Impact

- 影响 `IngestLogicalDiscFileUseCaseImpl`、`LogicalDiscRepository` 及其基础设施实现、`LogicalDiscAllocationService` 和文件跨盘状态写入。
- 不改变 MQ DTO 或 HTTP API；需确保候选 OPEN 盘在并发入盘时受事务/行锁保护，容量判断和落库不会超分配。
