## Why

外部系统通过 MQ 持续推送待刻录文件，但当前系统只有“单张光盘 + 一次 BURN 任务”的模型，缺少按容量聚合文件、形成逻辑盘并自动衔接选盘/刻录的业务对象。结果是文件无法可靠地攒批、满盘无法自动封盘，也需要人工选择光盘和光驱才能启动刻录。

## What Changes

- 新增 `LogicalDisc` 业务聚合：一个逻辑盘对应一张物理光盘，记录文件清单、文件块清单、逻辑容量、已用容量和生命周期状态。
- 逻辑盘容量小于物理光盘容量，默认按物理容量的 80% 计算并支持配置，预留坏块和刻录开销。
- 新增外部文件 MQ 接入：消息包含 `fileId`、`fileSize`、`filePath` 和文件块列表（`chunkId`、`chunkSize`、`chunkPath`）；按 `fileId` 幂等消费，校验文件块大小之和。
- 文件按顺序装入当前 `OPEN` 逻辑盘；装不下下一个文件时封盘并开启新逻辑盘，单文件超过逻辑盘容量时拒绝并进入失败处理。
- 逻辑盘封盘后自动选盘、选空闲光驱，创建带 `logicalDiscId` 的 `BURN` 任务，并跟踪 `BURNING/BURNED/BURN_FAILED` 状态。
- 扩展 `BurnSpec`、BURN 创建事件和流程上下文，可选携带 `logicalDiscId`；原有不带逻辑盘的手工 BURN 保持兼容。
- 选盘/选光驱失败时不丢文件、不自动重试硬件；逻辑盘保持待刻录状态，由兜底巡检或资源恢复后继续。
- 新增 Flyway 迁移、Repository、MQ 适配器、应用层协调器和查询模型；本变更不新增独立前端页面。

## Capabilities

### New Capabilities

- `logical-disc-ingestion`: 外部文件 MQ 接入、文件/文件块校验、逻辑盘容量聚合、幂等和封盘规则。
- `logical-disc-burn-orchestration`: 逻辑盘封盘后的物理盘与光驱选择、BURN 任务创建、状态回写和资源不足等待。

### Modified Capabilities

<!-- openspec/specs/ 当前没有既有主规格需要修改。 -->

## Impact

- `device-job-type`：新增 MQ 消息 DTO、逻辑盘查询 VO/PO。
- `device-job-domain`：新增 `LogicalDisc` 聚合、文件/块值对象、逻辑盘事件、Repository 端口；扩展 `BurnSpec` 可选 `logicalDiscId`。
- `device-job-case`：新增文件接入用例、封盘/选盘/刻录协调器、逻辑盘容量策略；扩展 BURN 上下文。
- `device-job-infrastructure`：新增 MQ 监听适配器、逻辑盘 Repository/Converter/Mapper、BURN payload 适配。
- `device-job-trigger`：新增逻辑盘只读查询端点，用于运维查看容量、状态、绑定光盘和刻录任务。
- `device-job-app`：新增 Flyway 迁移、MQ 配置；不引入新的调度入口。
- 测试：逻辑盘容量边界、消息幂等、封盘/选盘、BURN 关联和资源不足等待。
