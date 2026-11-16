# Spec Delta

## Purpose

定义单个文件归档时逻辑盘候选方案的确定性加权评分行为，使系统在满足容量与 FileBlock 不可拆分约束后，平衡新盘创建成本、最终容量利用率和当前文件跨盘程度。

## ADDED Requirements

### Requirement: Feasible allocation hard constraints

评分前系统 MUST 过滤不满足容量约束的方案；每个 FileBlock MUST 独立按 64KB 向上对齐且不可拆分，单块最大原始大小为 8MB。

#### Scenario: Block alignment is calculated independently

- **WHEN** 一个文件包含两个各 1 字节的 FileBlock
- **THEN** 评分和可行性判断 MUST 按两个 64KB 占用块计算，而不是先合计为 2 字节后统一对齐

#### Scenario: Oversized block is rejected

- **WHEN** 一个 FileBlock 的原始大小超过 8MB，或其对齐后容量超过任何可创建逻辑盘的有效可写容量
- **THEN** 系统 MUST 拒绝该归档方案，且不得产生部分分配结果

### Requirement: Weighted candidate score

可行方案 MUST 使用三个归一化到 0 至 100 的指标计算总分，默认权重为新盘成本 25%、最终容量利用率 60%、当前文件跨盘程度 15%，总分越高的方案越优。

#### Scenario: Utilization can outweigh single-disc placement

- **WHEN** 方案 A 使用 1 张盘、最终利用率为 40% 且文件单盘，方案 B 使用 2 张盘、最终利用率为 100% 且文件涉及 2 张盘
- **THEN** 按默认权重计算时 MUST 选择方案 B，A 得分为 64，B 得分为 92.5

#### Scenario: New-disc score is distinct from cross-disc score

- **WHEN** 两个方案都不创建新盘，但一个方案涉及 1 张盘、另一个方案涉及 2 张盘
- **THEN** 两个方案的新盘成本得分 MUST 相同，跨盘程度得分 MUST 分别为 100 和 50

### Requirement: Score metric definitions

评分 MUST 使用本次方案实际涉及的逻辑盘集合；新盘成本、最终容量利用率和当前文件跨盘程度 MUST 按明确的方案事实计算。

#### Scenario: Final utilization uses post-allocation state

- **WHEN** 一张 20GB 逻辑盘从已用 12GB 增加到 20GB，另一张 20GB 逻辑盘从 0GB 增加到 8GB
- **THEN** 容量利用率 MUST 为 `(20+8)/(20+20)*100 = 70`，而不是只用本次新增容量计算

#### Scenario: Unselected candidates are excluded

- **WHEN** 搜索过程中有 3 张候选盘，但最终方案只给其中 2 张盘分配了 FileBlock
- **THEN** 最终容量利用率的分子和分母 MUST 只统计这 2 张实际承载文件块的盘

### Requirement: Deterministic configurable weights

评分权重 MUST 可配置且权重总和为 100%；同一输入、同一权重和同一候选方案集合 MUST 产生稳定一致的比较结果，不得因浮点舍入导致排序不确定。

#### Scenario: Weight sensitivity can be evaluated

- **WHEN** 权重从 25/60/15 调整为 20/65/15 或 30/55/15
- **THEN** 系统 MUST 能在不改变容量硬约束和消息接口的情况下重新计算候选方案排序

### Requirement: Current-file scope

评分 MUST 只评价当前正在归档文件的候选方案，不得宣称已经最小化未来文件或全局历史跨盘文件数量。

#### Scenario: Future allocation is outside score guarantee

- **WHEN** 当前文件的最优方案填满了某张逻辑盘，导致未来文件可能需要更多跨盘分配
- **THEN** 当前评分结果 MUST 仍只对当前文件负责，不得作为全局最优保证
