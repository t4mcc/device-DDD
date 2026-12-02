## Why

刻录、清理、回迁目前都只能靠人工或固定流程触发，无法按“模式”灵活配置。业务需要多种策略配置：刻录可手动、满盘自动、定时；清理可手动、刻录完成后自动、定时；回迁也有手动/定时；同时需要指定光盘类型来决定选盘。缺少统一的策略配置实体，这些规则散落各处，难以维护和按策略执行业务。

## What Changes

- 新增独立策略配置实体 `OperationPolicy`，承载刻录、清理、回迁三类业务的执行策略与光盘类型。
- 新增策略值对象：
  - `BurnMode`：`MANUAL`（手动刻录）、`FULL_DISC`（满盘刻录）、`SCHEDULED`（定时刻录）
  - `CleanMode`：`MANUAL`（手动清理）、`AFTER_BURN`（刻录完成清理）、`SCHEDULED`（定时清理）
  - `MigrateMode`：`MANUAL`（手动回迁）、`SCHEDULED`（定时回迁）
  - `DiscModel`：复用现有光盘型号（CD_R / DVD_R / BD_R_25G 等）作为光盘类型，用于刻录选盘
- 新增 `OperationPolicyRepository` 端口与持久化，支持创建、更新、启用/停用和查询策略。
- 业务执行按策略决策：满盘/定时刻录自动触发 `BURN`，刻录后/定时清理自动触发 `CLEAN`，定时回迁自动触发 `MIGRATE`；手动模式仅由人工下发任务。
- 提供策略查询与更新接口。

## Capabilities

### New Capabilities

- `operation-policy`: 独立策略配置实体的定义、持久化、查询/更新，以及刻录/清理/回迁按策略决策执行业务的规则。

### Modified Capabilities

<!-- openspec/specs/ 当前没有既有主规格需要修改。 -->

## Impact

- `device-job-domain`：新增 `OperationPolicy` 聚合、`BurnMode`/`CleanMode`/`MigrateMode`/`DiscType` 值对象、`OperationPolicyRepository` 端口。
- `device-job-case`：新增策略查询/更新用例，以及按策略触发刻录/清理/回迁的决策服务。
- `device-job-infrastructure`：新增 `OperationPolicy` Repository/Mapper/Converter 与 Flyway 迁移。
- `device-job-trigger`：新增策略查询/更新端点。
- `device-job-app`：Flyway 迁移新增策略配置表。
- 测试：策略创建/更新、模式取值、满盘/定时触发决策、清理触发决策。
