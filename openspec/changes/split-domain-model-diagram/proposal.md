## Why

`docs/设备建模图.puml` 单张事件风暴图同时承载了领域层（聚合、值对象、领域事件、不变量）、应用层（Saga、Policy、Dispatcher）和读模型层，导致图过大、难以阅读，也模糊了“领域建模”与“流程编排”的边界。领域建模不应被 Saga 等应用编排概念污染——先有不变量，才有编排。

## What Changes

- **BREAKING（文档结构）**：将单一 `docs/设备建模图.puml` 拆分为按架构分层的多张 PlantUML 图：
  - `docs/领域模型图.puml`：仅含聚合、值对象、领域事件、领域不变量（规则 1~6）及聚合发布事件；**不含 Saga / Policy / Dispatcher / 读模型**。
  - `docs/应用编排图.puml`：仅含 TaskDispatcher、各 Saga、Policy（显式/自发现/HardwareFact/StateSync/Compensation）、AlarmService，以“消费事件 → 下发命令”方式引用领域事件名。
  - `docs/读模型图.puml`：仅含 7 个投影（六本台账 + 告警视图）及其来源事件。
- 新增 `docs/设备建模总览.puml`（或 README 索引）作为入口，链接/引用上述三张图，代表原图的整体视角。
- 保留并复用 `docs/lib_eventstorming.puml` 样式库；三张图共用一个 `!include`。
- 删除或归档原 `docs/设备建模图.puml`（内容迁移完毕后再处理），避免同一信息两份来源。
- 领域事件归属领域模型图（不随编排移动），编排图通过事件名引用，保持“单一发布者”语义可见。

## Capabilities

### New Capabilities
- `layered-domain-diagrams`: 定义分层事件风暴图的拆分契约——每张图的层级边界、必须包含/禁止包含的元素、跨图引用方式，以及总览入口。

### Modified Capabilities
<!-- 无。当前仓库无 openspec/specs/ 主规格，此为文档结构新建能力。 -->

## Impact

- **文档**：新增 / 重命名 `docs/*.puml`；原 `docs/设备建模图.puml` 迁移后移除。
- **无代码影响**：不改动 `device-job-*` 任何模块、API、数据库或运行时行为。
- **可验证性**：PlantUML 语法可编译渲染；层级边界可用“元素清单”静态核对。
- **关联**：依赖并引用既有 `full-refactor-based-on-uml` 的领域/编排/读模型定义，不改变其结论。
