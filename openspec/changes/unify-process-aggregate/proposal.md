## Why

`aggregate.process` 下的 `Burn`、`Scan`、`Move`、`Fetch`、`Flip` 五个流程聚合，生命周期代码几乎完全相同，差异只在少量业务字段；每增加一种流程，都要同步新增聚合、ID、`ProcessRepository.save` 重载、`ProcessConverter` 重载和字段映射。参考 `com.vale.hub` 的 `Process` 聚合，用“通用流程身份 + 业务规格”表达差异，可以消除重复，让聚合与 `process_record` 单表真正一一对应。

## What Changes

- **BREAKING**：用单一 `Process` 流程聚合替代 `Burn`/`Scan`/`Move`/`Fetch`/`Flip` 五个聚合。
- 新增 `ProcessId` 值对象；删除 `BurnId`/`ScanId`/`MoveId`/`FetchId`/`FlipId`。
- 新增 sealed `ProcessSpec` 与五个规格：`BurnProcessSpec`、`ScanProcessSpec`、`MoveProcessSpec`、`FetchProcessSpec`、`FlipProcessSpec`；流程类型由 `spec.type()` 派生，业务字段只存在于对应规格中。
- `Process` 统一维护 `processId`、`taskId`、`spec`、`status`、`attemptCount`，并约束状态迁移；聚合本身不承担设备命令发布。
- `ProcessRepository` 收敛为 `save(Process)`；`ProcessConverter` 收敛为单一 `Process <-> ProcessPO` 映射；`process_record` 表结构不变。
- 更新 Burn/Scan/Move/Fetch 的 manager、finalizer 与阶段类，改为构造对应 `ProcessSpec` 并保存通用 `Process`。
- 保留现有 `ProcessStatus` 语义（`RUNNING`/`COMPLETED`/`FAILED`/`CANCELLED`/`UNKNOWN`/`MANUAL_REQUIRED`），避免流程数据和人工处理语义变化；不引入参考项目的 `PENDING`/`SUCCESS`。
- 不改变任务调度、设备执行、流程阶段划分和对外 HTTP/WebSocket 接口。

## Capabilities

### New Capabilities

- `unified-process-aggregate`: 统一 `Process` 聚合、`ProcessSpec` 类型体系、生命周期迁移与单表持久化约定；替代按业务类型拆分的流程聚合。

### Modified Capabilities

<!-- openspec/specs/ 当前没有已归档的流程规格；本变更在能力层面替代 align-process-with-vale-hub 中“每类长流程独立聚合”的要求。 -->

## Impact

- `device-job-domain`：新增 `Process`、`ProcessId`、`ProcessSpec` 及五个规格；删除五个流程聚合与五个 ID；收敛 `ProcessRepository`。
- `device-job-case`：Burn/Scan/Move/Fetch manager、finalizer、阶段类改为使用通用聚合与规格。
- `device-job-infrastructure`：`ProcessConverter`、`ProcessRepositoryImpl` 改为单聚合映射。
- `device-job-type`：`ProcessPO` 字段保持不变，无需数据库迁移。
- 测试：补充 `Process` 状态迁移、规格类型派生、PO 往返映射；更新受影响的流程测试。
- 关系：本变更在领域模型层面替代 `align-process-with-vale-hub` 的“五类流程聚合”设计，但保留其 manager/executor/handler 分层与单流程表方向。
