# Proposal

## Why

业务已明确文件按到达顺序、文件块按原始顺序持续填充当前逻辑盘，放不下下一个完整块时允许舍弃尾部空间并封盘。现有整文件快速路径、大小文件分流和加权装箱搜索会绕开当前盘或回填其他盘，增加复杂度且不符合这项规则。

## What Changes

- 将逻辑盘分配统一为顺序装箱（Next Fit）：按策略下逻辑盘 ID 升序选择当前 OPEN 盘，按输入顺序逐块处理。
- 当前盘无法容纳下一个 64-KiB 对齐后的完整块时，立即封盘，保持真实已用容量，切换下一张已有 OPEN 盘或创建新盘；不回填、不重排、不优先追求整文件单盘。
- 精确写满时立即封盘；文件结束且当前盘仍有空间时保留 OPEN，供下一个文件继续使用。
- 封盘事件在入盘事务提交后进入现有刻录编排，保留自动、手动和定时刻录策略及设备串行调度。
- 区分实际承载本文件的盘与全部发生变更的盘，确保仅封盘的旧盘也被保存并发布事件。
- 移除大小文件阈值、加权评分、分支限界求解及其专用配置和装配；更新相关说明。
- **BREAKING**：新入盘文件的盘选择和封盘时机改变；旧的大小文件阈值不再生效。既有块映射不重分配。

## Capabilities

### New Capabilities

- `logical-disc-allocation`: 定义顺序入盘、不可拆分块、尾部空间封盘、变更持久化以及提交后刻录触发的行为契约。

### Modified Capabilities

无。当前 `openspec/specs` 没有已发布能力，本变更建立上述能力规范。

## Impact

- 领域层：`LogicalDiscAllocationServiceImpl`、`LogicalDiscAllocation`、`LogicalDisc` 及旧 allocation strategy / packing solver / score / threshold 类型。
- 应用与基础设施：入盘用例、策略与 OPEN 盘锁定、候选盘顺序、封盘事件与 `LogicalDiscBurnCoordinator` 的衔接。
- 启动配置：`DomainServiceConfig`、`application.yml`；文档：`AGENTS.md` 中的分配规则。
- 不更改消息 DTO、文件主状态、跨盘索引和既有数据库结构；无历史数据搬迁。已有多张 OPEN 盘按 ID 顺序逐张消费。
- 与未实施的 `multi-objective-logical-disc-allocation` 在目标上冲突：实施本变更时以顺序装箱为准，不合入其评分方案；本轮不修改或归档其他变更。
