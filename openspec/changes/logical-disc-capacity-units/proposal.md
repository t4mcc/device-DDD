# Proposal

## Why

逻辑盘容量、地址和持久化字段本来都以字节表达，额外引入 64 KiB 单位会增加转换和抽象，却不会比对齐后的整数 `long` 字节计算提供更多精度。统一使用 `long` 字节并保留 64 KiB 对齐，可以获得纯整数容量运算，同时保持模型和边界简单一致。

## What Changes

- 所有逻辑盘容量、已用容量、剩余容量、Block 占用和地址偏移统一使用 `long` 字节计算。
- Block 原始字节大小继续向上对齐到 64 KiB，使用整数取模和 `Math.addExact`，不使用浮点数或 `BigDecimal`。
- 不引入 64 KiB 容量单位值对象，不在分配过程进行单位数与字节数之间的往返转换。
- 保持 Next Fit、逻辑盘 ID 顺序、Block 原始顺序、放不下即封盘及不回填尾部规则。
- 保持每块最大 8 MiB、数据库字段、DTO、API、事件、幂等、跨盘和事务行为不变。

## Capabilities

### New Capabilities

- `logical-disc-capacity-units`: 定义逻辑盘分配统一使用对齐后的整数 `long` 字节进行容量计算。

### Modified Capabilities

无。顺序分配行为由 `sequential-logical-disc-allocation` 变更定义，本次不改变其策略。

## Impact

- 领域层：`BlockSize` 和 `LogicalDiscAllocationServiceImpl` 的容量计算及注释。
- `LogicalDisc`、`LogicalDiscSpec`、`BlockLocation`、PO、DTO 和 API 继续使用字节，无数据库迁移。
- 不改变盘型号容量、设备行为或 Next Fit 结果；不增加依赖。
