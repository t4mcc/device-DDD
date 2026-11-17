# Design

## Context

见 `proposal.md` 中的动机，行为契约见 `specs/logical-disc-capacity-units/spec.md`。逻辑盘规格、聚合、Block 地址、PO、DTO 和 API 均以字节表达；`BlockSize` 已能用整数运算得到 64 KiB 对齐占用。额外的 64 KiB 单位对象会让分配器在单位数和字节数之间转换，增加认知与维护成本。

## Goals / Non-Goals

**Goals:**

- 所有容量和地址统一使用有明确 `Bytes` 语义的 `long`。
- 保留 64 KiB 对齐、整数计算和 checked arithmetic。
- 保持 Next Fit 和全部外部字节契约不变。

**Non-Goals:**

- 不引入 64 KiB 容量单位值对象或 8 MiB 计算单位。
- 不使用浮点数或 `BigDecimal` 计算容量。
- 不恢复多目标评分、Best Fit 或装箱求解器。
- 不修改数据库、DTO、API 或事件字段。

## Decisions

### 1. `BlockSize` 集中负责 64 KiB 字节对齐

`BlockSize.allocatedBytes()` 使用整数取模判断是否已对齐；未对齐时以 `Math.addExact` 补齐到下一个 64 KiB 边界。返回值始终是字节，调用方不接触单位数。

这种表示保留纯整数计算和溢出保护，同时避免新增容量类型及转换方法。

### 2. Next Fit 全程使用字节变量

分配器使用 `remainingBytes`、`occupiedBytes`、`blockAllocatedBytes` 和 `startOffsetBytes`。比较、累计和地址计算都在同一单位内完成；累计与偏移使用 `Math.addExact`。

Block 原始大小 `fileBytes` 与对齐占用 `occupiedBytes` 保持独立：前者用于文件有效大小，后者用于逻辑盘地址空间和容量扣减。

### 3. 非对齐逻辑盘容量保留真实字节语义

逻辑盘容量不要求能被 64 KiB 整除。Block 占用已经向上对齐，因此不足 64 KiB 的尾部自然无法容纳任何 Block；不需要将盘容量向下转换为单位，也不需要聚合提前封盘。只有精确写满，或 Next Fit 实际发现下一块放不下时才封盘。

### 4. 字节边界保持不变

`LogicalDisc`、`LogicalDiscSpec`、`BlockLocation`、持久化 PO、DTO、API 和事件继续使用字节，无转换层和数据迁移。

## Risks / Trade-offs

- [变量单位混淆] → 容量变量使用 `Bytes` 后缀，注释明确原始大小与对齐占用的差别。
- [对齐溢出或累计溢出] → 使用 `Math.addExact`，失败时显式抛出异常。
- [非对齐盘容量尾部不可用] → 由对齐 Block 与真实剩余字节直接比较自然体现，不引入额外状态。

## Migration Plan

1. 移除容量单位值对象及其调用，恢复 `BlockSize` 的对齐字节入口。
2. 将分配器容量变量统一为 `long` 字节并保留 checked arithmetic。
3. 设置 Java 17，运行 `./mvnw.cmd -pl device-job-app -am -DskipTests clean compile`。
4. 执行 OpenSpec 严格校验和 `git diff --check`；无 schema/data migration。
