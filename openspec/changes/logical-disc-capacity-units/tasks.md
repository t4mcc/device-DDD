# Tasks

## 1. 对齐字节计算

- [x] 1.1 移除 `AllocationUnits` 容量单位值对象，确认生产源码不再存在单位数与字节数之间的容量转换。
- [x] 1.2 由 `BlockSize.allocatedBytes()` 集中执行 64 KiB 向上对齐，使用整数取模和 `Math.addExact`，保持 8 MiB、2 MiB 和 2.1 MiB 的对齐字节结果。

## 2. 分配器统一字节语义

- [x] 2.1 将 Next Fit 的逻辑盘剩余量、Block 对齐占用、本轮累计占用和地址偏移统一为 `long` 字节变量，并使用 `Bytes` 后缀明确单位。
- [x] 2.2 保持 Block 原始大小与对齐占用分别累计，地址使用 `Math.addExact` 计算，逻辑盘每文件只调用一次 `addFile`。
- [x] 2.3 移除不足 64 KiB 时聚合提前封盘的行为；保留精确写满自动封盘，以及下一块实际放不下时由 Next Fit 封盘。

## 3. 兼容性与验证

- [x] 3.1 确认 `LogicalDisc`、`LogicalDiscSpec`、`BlockLocation`、PO、DTO、API 和事件继续使用字节，无数据库迁移。
- [x] 3.2 设置 Java 17，运行 `./mvnw.cmd -pl device-job-app -am -DskipTests clean compile`，并执行 `openspec.cmd validate logical-disc-capacity-units --strict` 与 `git diff --check`；不修改或运行测试。
