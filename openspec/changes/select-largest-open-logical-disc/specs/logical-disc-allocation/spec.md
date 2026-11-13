# Spec Delta

## Purpose

定义文件按桶绑定策略选择逻辑盘及分配文件块的行为，使单盘和跨盘文件的容量判断、块位置、跨盘状态及失败回滚保持一致。候选逻辑盘按剩余容量优先使用，避免无视已有可用空间而直接创建新盘。

## ADDED Requirements

### Requirement: Bucket-scoped writable candidates
系统 SHALL 按文件消息的桶名称找到桶及其绑定策略，仅使用该策略下的 OPEN 逻辑盘作为已有候选盘；桶不存在或未绑定策略时 MUST 拒绝入盘。

#### Scenario: Isolate candidates by strategy
- **WHEN** 目标策略有多张 OPEN 盘，其他策略也有 OPEN 盘，且目标策略存在 SEALED 盘
- **THEN** 只有目标策略的 OPEN 盘参与本次分配

#### Scenario: Missing bucket strategy
- **WHEN** 桶不存在或桶未绑定策略
- **THEN** 入盘失败且不创建文件、块或逻辑盘

### Requirement: Largest remaining capacity first
系统 SHALL 优先使用剩余容量最大的候选盘，剩余容量为固定容量减已用空间；相同时 MUST 按逻辑盘 ID 升序选择。没有 OPEN 候选盘时 SHALL 按策略容量创建第一张盘。

#### Scenario: Choose largest rather than oldest
- **WHEN** 较小 ID 的候选盘剩余 128KiB，较大 ID 的候选盘剩余 256KiB
- **THEN** 首先选择剩余 256KiB 的盘

#### Scenario: No open candidates
- **WHEN** 目标策略没有 OPEN 逻辑盘
- **THEN** 创建同策略的第一张逻辑盘，再判断整文件是否能放入

#### Scenario: New disc avoids unnecessary fragmentation
- **WHEN** 文件对齐后需要 10GiB，所有已有 OPEN 盘最多剩余 2GiB，但新逻辑盘容量为 20GiB
- **THEN** 创建一张新逻辑盘并将文件作为单盘文件写入，不把文件拆到已有 OPEN 盘

### Requirement: Whole-file capacity determines allocation path
系统 SHALL 以所有块各自按 64KiB 向上对齐后的占用之和判断整文件是否能放入所选最大盘。能放下时 MUST 将所有块放在该盘；放不下时 SHALL 进入跨盘分配，不得仅为保持单盘而跳过已有最大盘另开空盘。

#### Scenario: Entire file fits exactly
- **WHEN** 文件对齐后总占用等于最大候选盘剩余空间
- **THEN** 所有块进入该盘，文件为单盘文件，盘因写满而封盘

#### Scenario: Raw size fits but aligned size does not
- **WHEN** 文件有两个各 1 字节的块，而最大盘剩余 64KiB
- **THEN** 按 128KiB 总占用进入跨盘分配，不得按原始 2 字节判定单盘

### Requirement: Cross-disc allocation minimizes disc count
系统 SHALL 在满足全部文件块分配和容量约束的方案中优先选择实际使用逻辑盘数量最少的方案；仅在盘数相同时优先复用已有 OPEN 盘，再以所选逻辑盘总剩余容量比较空间利用率。文件块不得拆分或跳过；单块超过逻辑盘容量时 MUST 拒绝整次入盘。

#### Scenario: Fewer new discs beat reuse
- **WHEN** 文件对齐后需要 35GB，新盘容量为 20GB，已有盘剩余 5GB 和 8GB
- **THEN** 使用两张新盘 MUST 优先于使用两张已有盘加一张新盘

#### Scenario: Reuse wins when disc count ties
- **WHEN** 文件对齐后需要 35GB，新盘容量为 20GB，已有盘剩余 18GB 和 17GB
- **THEN** 两张已有盘 MUST 优先于创建两张新盘

#### Scenario: Oversized block
- **WHEN** 单个文件块超过新逻辑盘容量
- **THEN** 整次入盘失败，不保留本次容量、状态、文件块或跨盘关系变更

#### Scenario: BFD is heuristic only
- **WHEN** 实现使用按对齐后块大小降序的 Best-Fit Decreasing 生成跨盘候选方案
- **THEN** 系统 MUST NOT 将 BFD 单独描述为全局最少盘数的保证

### Requirement: Cross-disc state reflects actual block locations
系统 SHALL 根据本文件块实际引用的不同逻辑盘数量确定跨盘状态。仅检查但未承载本文件块的盘 MUST NOT 计入。单盘文件 MUST 无跨盘冗余关系；跨盘文件的冗余关系 MUST 与实际块盘位去重集合相同。

#### Scenario: First candidate fits no blocks
- **WHEN** 已有盘剩余 64KiB 而下一个块占用 128KiB，该盘封盘后全部文件块进入一张新盘
- **THEN** 文件最终为单盘文件，未承载文件块的旧盘不计入实际使用盘集合

### Requirement: Atomic and idempotent allocation
系统 MUST 原子保存本次盘状态、文件、文件块和跨盘关系，提交后才发布封盘事件。并发入盘 MUST 不重叠分配地址或超出盘容量；同文件 ID 相同内容重复投递 SHALL 返回既有结果且不重复占用空间。

#### Scenario: Concurrent allocation within one strategy
- **WHEN** 两个文件同时进入同一策略
- **THEN** 每次分配使用受并发保护的最新容量，已提交块地址不重叠

#### Scenario: Repeated identical file
- **WHEN** 已成功入盘的文件以相同 ID 和内容再次投递
- **THEN** 不重复创建文件块、增加已用空间或发布封盘事件
