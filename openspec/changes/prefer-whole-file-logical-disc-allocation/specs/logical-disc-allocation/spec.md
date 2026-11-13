# Spec Delta

## Purpose

定义文件归档时按对齐后的 FileBlock 容量选择逻辑盘的字典序规则，保证整文件优先、跨盘数量最少、同盘数优先复用已有 OPEN 盘，并使容量约束和失败行为可验证。

## ADDED Requirements

### Requirement: Whole-file single-disc priority
系统 SHALL 在跨盘分配前优先判断整文件是否能放入一张已有 OPEN 逻辑盘；若不能但一张新逻辑盘可以容纳，系统 MUST 创建一张新盘并将文件完整放入该盘。

#### Scenario: Existing disc fits whole file
- **WHEN** 一张已有 OPEN 逻辑盘的剩余容量大于或等于全部 FileBlock 对齐后占用之和
- **THEN** 所有 FileBlock MUST 分配到该盘，文件 MUST 为单盘文件

#### Scenario: New disc avoids fragmentation
- **WHEN** 文件对齐后需要 10GB，所有已有 OPEN 盘最多剩余 2GB，且新逻辑盘容量为 20GB
- **THEN** 系统 MUST 创建一张新逻辑盘完整分配文件，不得拆分到已有 OPEN 盘

### Requirement: Minimum-disc lexicographic allocation
超大文件跨盘时，系统 MUST 在满足所有 FileBlock 分配和容量约束的方案中优先选择实际使用逻辑盘数量最少的方案；仅在盘数相同时才比较已有 OPEN 盘复用数量和空间利用率。

#### Scenario: New discs beat a three-disc reuse plan
- **WHEN** 文件对齐后需要 35GB，新盘容量为 20GB，已有 OPEN 盘剩余 5GB 和 8GB
- **THEN** 系统 MUST 使用两张新盘分配 20GB 和 15GB，不得选择需要三张盘的 5GB、8GB 加新盘方案

#### Scenario: Existing discs win when disc count ties
- **WHEN** 文件对齐后需要 35GB，新盘容量为 20GB，已有 OPEN 盘剩余 18GB 和 17GB
- **THEN** 系统 MUST 使用两张已有 OPEN 盘，不得创建新盘

#### Scenario: Fragmented old discs do not increase disc count
- **WHEN** 文件对齐后需要 35GB，新盘容量为 20GB，已有 OPEN 盘各剩余 2GB 且共有四张
- **THEN** 系统 MUST 使用两张新盘，不得为了复用旧盘而使用五张或更多逻辑盘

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
