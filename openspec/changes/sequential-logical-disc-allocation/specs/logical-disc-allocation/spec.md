# Spec Delta

## Purpose

定义文件到达后按完整文件块的原始顺序连续填充逻辑盘的业务行为，明确容量对齐、尾部空间封盘和跨盘状态。保证分配结果、封盘状态与刻录触发一致，允许以少量未使用尾部空间换取确定的顺序处理流程。

## ADDED Requirements

### Requirement: Allocate blocks sequentially on the current disc
系统 SHALL 按输入文件块列表的原始顺序分配不可拆分块，使用每块向上对齐至 64 KiB 的容量。系统 SHALL 优先使用所属策略下 ID 最小的 OPEN 盘，再依次使用其他已有 OPEN 盘，全部用尽后才创建新盘；不得根据块大小、文件大小、剩余容量或整文件单盘目标跳过当前盘。

#### Scenario: Continue the current disc across file arrivals
- **GIVEN** 当前逻辑盘尚有空间，且另有一张剩余空间更大的 OPEN 盘
- **WHEN** 下一个文件到达，首块可以放入当前盘
- **THEN** 该块追加在当前盘已有占用地址之后，后续块按输入顺序继续分配
- **AND** 不因其他盘可以容纳整个文件而切换到其他盘

#### Scenario: Use existing discs in deterministic order
- **GIVEN** 同一策略下存在多张 OPEN 盘，其 ID 分别为 10、20、30
- **WHEN** 文件入盘需要依次切换逻辑盘
- **THEN** 分配顺序为 10、20、30，只有需要继续切换时才创建新盘

### Requirement: Seal a disc when the next block cannot fit
当前盘剩余容量小于下一个完整块的对齐占用容量时，系统 SHALL 立即将当前盘变为 SEALED，保留真实已用容量，向下一张盘重试同一块。系统 SHALL 不跳过该块尝试后续小块，不再向已封盘的尾部空间分配任何文件块，也不得把尾部空间伪记为已使用。

#### Scenario: Leave the tail unused rather than backfill
- **GIVEN** 当前非空盘剩余 5 GiB，下一个文件的块依次占用 6 GiB 和 1 GiB，下一张盘可容纳两块
- **WHEN** 处理 6 GiB 块
- **THEN** 当前盘立即封盘且仍剩余 5 GiB，6 GiB 块和后续 1 GiB 块按顺序进入下一张盘
- **AND** 当前盘即使未接收本文件的任何块，其封盘状态仍被保存

#### Scenario: Seal and retry through multiple existing discs
- **GIVEN** 当前盘和下一张非空 OPEN 盘都无法容纳下一个块，再下一张盘可以容纳
- **WHEN** 分配该块
- **THEN** 前两张盘依次封盘，该块完整分配到可以容纳它的下一张盘，且只分配一次

### Requirement: Preserve exact-full and end-of-file lifecycle behavior
系统 SHALL 在占用容量恰好达到逻辑盘容量时封盘；文件处理结束且最后一张盘仍有空间时 SHALL 保留该盘为 OPEN。封盘不得重复产生有效封盘通知；没有待分配块时不得预先创建下一张盘。

#### Scenario: Last block fills the disc exactly
- **WHEN** 文件最后一块的对齐容量恰好等于当前盘剩余容量
- **THEN** 当前盘变为 SEALED 且剩余容量为零，不创建额外空盘

#### Scenario: Retain the partial final disc
- **WHEN** 文件最后一块分配完成后当前盘仍有剩余容量
- **THEN** 当前盘保持 OPEN，供后续文件继续追加

### Requirement: Persist allocation and seal changes atomically
系统 SHALL 在同一入盘事务内保存全部变更盘、文件、块位置及跨盘索引。仅因容量不足而封盘的盘 SHALL 包含在变更集合中；本文件是否跨盘 SHALL 仅根据实际块位置判定。事务失败 SHALL 不保留部分入盘结果，也不得触发刻录。

#### Scenario: A seal-only disc does not make the file cross-disc
- **GIVEN** 旧盘因首块放不下而封盘，本文件全部块落在同一张新盘
- **WHEN** 入盘事务提交
- **THEN** 旧盘的 SEALED 状态和新盘、文件及块位置同时保存，文件跨盘标志为 false

#### Scenario: A file spans multiple carrying discs
- **WHEN** 本文件的块实际分配到两张或更多逻辑盘并提交
- **THEN** 文件跨盘标志为 true，跨盘关系仅包含实际承载该文件块的盘
- **AND** 该文件仍须等待所有承载盘完成才能归档

#### Scenario: Persistence fails after a seal decision
- **WHEN** 分配过程中决定封盘，但保存文件或块位置失败
- **THEN** 本次所有持久化变更回滚，不发布本次封盘通知或创建刻录任务

### Requirement: Trigger burning after committed sealing
系统 SHALL 在入盘事务提交后通知刻录编排处理封盘结果。自动满盘刻录策略 SHALL 将因下一个块放不下而提前封盘的盘视为可刻录盘；手动和定时策略 SHALL 继续遵循各自触发规则。系统 SHALL 不等待前盘硬件刻录完成才分配后续块，并保留设备任务串行和无资源时可重试的行为。

#### Scenario: Automatic burning of a disc with unused tail
- **GIVEN** 策略配置为自动满盘刻录且刻录资源可用
- **WHEN** 因下一个块放不下而封盘的入盘事务提交
- **THEN** 该盘进入刻录编排，即使真实已用容量小于盘容量
- **AND** 后续块的位置已在同一入盘事务中保存，无须等待刻录完成

#### Scenario: Preserve manual and scheduled policies
- **WHEN** 手动或定时刻录策略下的盘因放不下下一个块而封盘并提交
- **THEN** 该盘等待手动触发或定时触发，不因封盘通知立即自动刻录

### Requirement: Reject impossible blocks before changing allocation
若任何块的对齐占用容量超过策略的新盘容量，系统 SHALL 拒绝整个文件并报告容量错误，在拒绝前不得封盘、分配块位置或创建新盘。系统 SHALL 保留既有重复文件幂等规则；历史块映射不得因新算法被重新分配。

#### Scenario: A later block exceeds empty-disc capacity
- **GIVEN** 文件前面的块可放入，但后面的某块对齐后超过新盘容量
- **WHEN** 请求入盘
- **THEN** 整个请求失败，已有 OPEN 盘状态及占用不变，没有新盘、块映射或封盘通知

#### Scenario: Repeat a previously accepted file
- **WHEN** 已成功入盘的文件以相同 ID 和相同内容再次到达
- **THEN** 返回既有幂等结果，不再次占用容量、封盘或搬移历史块
