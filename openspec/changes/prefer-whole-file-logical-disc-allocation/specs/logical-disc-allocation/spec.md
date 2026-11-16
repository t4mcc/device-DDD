# Spec Delta

## Purpose

定义文件归档时按对齐后的 FileBlock 容量选择逻辑盘的字典序规则，优先填充已有 OPEN 盘，再减少新盘数量，并使容量约束和失败行为可验证。

## ADDED Requirements

### Requirement: Existing-disc utilization priority
系统 MUST 优先将 FileBlock 分配到已有 OPEN 逻辑盘以减少其剩余空间；不得仅因一张新逻辑盘可以容纳整个文件而跳过已有盘。FileBlock MUST 不可拆分，但同一文件的不同 FileBlock MAY 分配到不同逻辑盘。

#### Scenario: Existing disc space is filled before creating a new disc
- **WHEN** 已有 OPEN 逻辑盘剩余 4GB，文件由两个各 4GB 的 FileBlock 组成，且新逻辑盘容量为 20GB
- **THEN** 一个 FileBlock MUST 分配到已有盘，另一个 FileBlock MUST 分配到新盘

#### Scenario: New disc receives blocks that do not fit existing discs
- **WHEN** 文件包含的剩余 FileBlock 均无法放入已有 OPEN 盘
- **THEN** 系统 MUST 创建新逻辑盘承载这些块，不得拆分单个 FileBlock

### Requirement: Existing-disc-first lexicographic allocation
系统 MUST 先最小化已有 OPEN 逻辑盘分配后的剩余容量；在此目标相同的方案中 MUST 优先减少新建逻辑盘数量，再比较实际使用逻辑盘数量和总剩余容量。

#### Scenario: Existing disc utilization beats whole-file placement on a new disc
- **WHEN** 文件包含可填满已有 OPEN 盘的 FileBlock，且新盘可容纳整个文件
- **THEN** 系统 MUST 先分配可放入已有盘的块，再使用新盘承载其余块

#### Scenario: Fewer new discs break utilization ties
- **WHEN** 两个方案对已有 OPEN 盘产生相同剩余容量，但其中一个方案使用更少新盘
- **THEN** 系统 MUST 选择新盘数量更少的方案

#### Scenario: File blocks remain indivisible
- **WHEN** 单个 FileBlock 大于已有盘剩余容量
- **THEN** 该 FileBlock MUST NOT 被拆分以填充剩余空间

### Requirement: FileBlock capacity and placement constraints
系统 MUST 使用每个 FileBlock 分别按 64KB 对齐后的占用参与容量和方案比较；FileBlock MUST 不可拆分，任何逻辑盘分配后的实际占用 MUST 不超过其可用容量。

#### Scenario: Alignment changes feasibility
- **WHEN** 文件包含两个各 1 字节的 FileBlock，逻辑盘剩余容量为 64KB
- **THEN** 文件总占用 MUST 按 128KB 计算，不能按原始 2 字节判定为可单盘分配

#### Scenario: Oversized block fails atomically
- **WHEN** 单个 FileBlock 的对齐后占用超过新逻辑盘容量
- **THEN** 整次入盘 MUST 失败，且不得保留容量、文件块位置或跨盘关系变更

### Requirement: Algorithm guarantee boundary
系统文档和实现 MUST 区分“BFD 启发式候选方案”和“全局最少盘数保证”；仅使用 BFD 时 MUST NOT 声称已保证数学上的最少盘数。

#### Scenario: Heuristic is not claimed as proof
- **WHEN** 实现使用按块大小降序的 Best-Fit Decreasing 生成分配方案
- **THEN** 该方案 MUST 被描述为启发式，不能直接作为满足全局最少盘数的证明
