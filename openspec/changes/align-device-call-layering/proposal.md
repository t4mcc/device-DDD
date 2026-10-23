## Why

上一版“把所有设备调用放进领域服务”的提案会把单聚合原子动作也塞进领域服务，违反项目既定粒度原则。需要按“单聚合原子动作 → 聚合方法 + 端口；跨聚合规则 → 领域服务；多领域服务 → 应用层用例编排”重新对齐，避免为了分层而过度抽象。

## What Changes

- 明确并固化三条执行粒度原则：
  1. **单聚合原子动作**：用例/actions 调聚合方法，并由同一处调用 `DeviceExecution` 端口发指令；不新增领域服务。
  2. **跨聚合编排规则**：放领域服务（如 `DiscMoveService` 的移盘/还盘），领域服务可依赖领域端口，但不访问仓储、不发布事件、不管理事务。
  3. **多领域服务按用例串联**：由应用层用例或 Process Manager 编排（如刻录流程 = 移盘 → 刻录 → 还盘）。
- 审计现有设备调用，按上述规则分类；保留合规的原子调用，不引入通用 `DeviceOperationService`。
- 修正审计中发现的越界：应用层不应把跨聚合规则写成一段大编排；领域服务不应访问 Repository/EventBus/事务。
- 在 `AGENTS.md` 和 OpenSpec 规格中固化规则，作为后续代码审查依据。
- 不改变 HTTP API、领域事件、数据库、前端协议或现有流程行为。

## Capabilities

### New Capabilities

- `device-call-layering`: 设备调用的执行粒度规则：原子动作、跨聚合领域服务、应用层编排的职责边界与调用顺序。

### Modified Capabilities

<!-- openspec/specs/ 为空，无既有主规格需要修改。 -->

## Impact

- `AGENTS.md`：新增/完善执行粒度原则。
- `device-job-domain`：保留 `DiscMoveService` 作为跨聚合领域服务；不新增原子设备服务。
- `device-job-case`：审计手动用例与 MOVE/BURN/SCAN/MIGRATE actions，保持“端口成功 → 聚合方法”的原子调用方式；仅在发现跨聚合规则散落时收敛。
- `docs/应用编排图.puml`、`docs/领域模型图.puml`：标注原子动作、领域服务、应用编排边界。
- 测试：以现有测试为主；如修正越界代码，补对应回归测试。
