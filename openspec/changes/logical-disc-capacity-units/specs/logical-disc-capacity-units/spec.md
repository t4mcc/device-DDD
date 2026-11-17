# Spec Delta

## Purpose

定义逻辑盘容量运算统一使用 `long` 字节，并保留 Block 的 64 KiB 对齐规则。容量、地址、存储和外部契约使用同一单位，避免额外容量单位转换。

## ADDED Requirements

### Requirement: Align block allocation in integer bytes
系统 SHALL 使用整数运算将正的 Block 原始字节数向上对齐到 64 KiB 的整数倍，并以对齐后的 `long` 字节数表示占用。计算 SHALL 不使用浮点数或 `BigDecimal`，发生溢出时 SHALL 明确拒绝，不得静默回绕。

#### Scenario: Align common block sizes
- **WHEN** 系统计算 8 MiB、2 MiB 和 2.1 MiB 的 Block 占用字节
- **THEN** 结果分别为 8,388,608、2,097,152 和 2,228,224 字节

#### Scenario: Reject alignment overflow
- **WHEN** Block 字节数向上对齐会超出 `long` 范围
- **THEN** 系统明确报告容量计算失败，不返回负值、截断值或回绕值

### Requirement: Use bytes consistently throughout allocation
分配处理期间，逻辑盘总容量、已用容量、剩余容量、Block 对齐占用、累计占用及地址偏移 SHALL 全部使用 `long` 字节。系统 SHALL 不引入另一种容量单位或在容量单位与字节之间往返转换。

#### Scenario: Compare an aligned block against remaining bytes
- **GIVEN** 当前逻辑盘剩余 2,162,688 字节
- **WHEN** 下一个 Block 对齐后占用 2,228,224 字节
- **THEN** 系统判定当前逻辑盘无法容纳该 Block，不得部分写入或扣减容量

#### Scenario: Maintain capacity invariants
- **WHEN** 任意有效分配完成
- **THEN** 已用字节不超过总容量字节，剩余字节等于总容量字节减去已用字节

### Requirement: Preserve allocation and external behavior
数据库字段、DTO、API、事件和 Block 地址 SHALL 继续使用字节。统一字节计算不得改变 Block 位置、逻辑盘选择、封盘决定、文件跨盘结果或 Next Fit 顺序。

#### Scenario: Preserve an aligned byte offset
- **WHEN** 已分配地址为 2,228,224 字节
- **THEN** 持久化和对外可见偏移仍为 2,228,224 字节
- **AND** 分配过程不需要转换为另一种容量单位

#### Scenario: Retain Next Fit behavior
- **GIVEN** 相同的 Block 列表和逻辑盘字节容量
- **WHEN** 系统使用对齐后的 `long` 字节执行分配
- **THEN** Block 位置、封盘集合、剩余字节和跨盘结果保持既有行为
