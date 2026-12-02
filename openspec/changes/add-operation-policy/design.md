## Context

系统已有统一任务模型与若干自动触发点：逻辑盘满盘后会触发选盘/刻录（`LogicalDiscBurnCoordinator`），刻录成功后文件归档（`FileArchiveStatePolicy`），以及 `CLEAN`/`MIGRATE` 任务。目前这些触发行为是写死的，无法按“手动/满盘/定时/刻录后/定时”等模式配置。

业务需要一套独立的策略配置：刻录可手动、满盘、定时；清理可手动、刻录后、定时；回迁可手动、定时；并指定光盘类型用于选盘。策略是独立实体，业务执行时按策略决策，而不是把模式硬编码在任务里。

## Goals / Non-Goals

**Goals:**

- 用独立的 `OperationPolicy` 实体表达刻录/清理/回迁模式与光盘类型。
- 策略可创建、查询、更新、启用/停用。
- 业务执行（自动触发刻录/清理/回迁）统一通过策略决策，不在各触发点重复硬编码。

**Non-Goals:**

- 不做前端管理页面；只提供查询/更新接口。
- 不引入新的调度框架，复用现有 `@Scheduled` 兜底巡检。
- 不改变现有 `BURN`/`CLEAN`/`MIGRATE` 的硬件执行链路，只在触发决策层接入策略。
- 本次不实现复杂的按设备/租户多策略路由，先按“单一启用策略”设计。

## Decisions

### 1. `OperationPolicy` 作为独立聚合，只持有配置值

`OperationPolicy` 是独立聚合根，字段为 `policyId`、`name`、`burnMode`、`cleanMode`、`migrateMode`、`discType`、`enabled`。它不引用 `Task`、`LogicalDisc` 或 `File` 对象，只保存配置值。

- `burnMode`/`cleanMode`/`migrateMode`/`discType` 用值对象/枚举表达，非法取值在构造时拒绝。
- 提供 `disable()`/`enable()` 控制是否驱动自动业务。
- **理由**：策略是纯配置，作为独立聚合避免与业务对象耦合，便于替换和查询。
- **备选**：把模式字段直接放到任务/逻辑盘上。放弃，因为模式是全局业务规则，散落到各对象会导致同一规则多处维护。

### 2. 单一启用策略，决策服务统一读取

`OperationPolicyRepository` 提供 `findActive()`（返回 `enabled=true` 的策略）。`OperationPolicyDecider` 是唯一读取策略、输出“是否自动触发 + 如何触发”的应用服务。

- 若没有启用策略，则不执行任何自动触发（等价于全手动）。
- 手动模式（`MANUAL`）只允许人工下发任务，决策服务返回“不触发”。
- **理由**：单一入口保证所有自动触发逻辑遵循同一策略，避免多个 scheduler 各自判断。

### 3. 模式枚举定义

- `BurnMode`：`MANUAL`、`FULL_DISC`、`SCHEDULED`
- `CleanMode`：`MANUAL`、`AFTER_BURN`、`SCHEDULED`
- `MigrateMode`：`MANUAL`、`SCHEDULED`
- `DiscModel`：复用现有光盘型号枚举（`CD_R`、`DVD_R`、`BD_R_25G` 等）作为光盘类型，避免重复建模。

### 4. 接入现有触发点

`OperationPolicyDecider` 作为门控，接入现有自动触发点：

- **满盘刻录**：`LogicalDiscBurnCoordinator` 在满盘时调用 `decider.shouldBurnOnFull()`，仅 `FULL_DISC` 时创建 `BURN`。
- **定时刻录**：新增 `@Scheduled` 巡检，按 `SCHEDULED` 对满足条件的逻辑盘创建 `BURN`。
- **刻录后清理**：`FileArchiveStatePolicy` 或新策略服务在 BURN 成功后调用 `decider.shouldCleanAfterBurn()`，仅 `AFTER_BURN` 时创建 `CLEAN`。
- **定时清理**：`@Scheduled` 巡检，按 `SCHEDULED` 对已归档且在线文件创建 `CLEAN`。
- **定时回迁**：`@Scheduled` 巡检，按 `SCHEDULED` 创建 `MIGRATE`。
- 手动模式由 `TaskController` 人工接口照常创建任务，不经决策服务。

### 5. 光盘类型用于选盘

`discType` 直接复用现有 `DiscModel`（光盘型号）：`LogicalDiscBurnCoordinator` 选盘时过滤 `Disc.model` 与策略 `discModel` 一致的光盘；策略为空的旧策略不做类型过滤。

- **理由**：`DiscModel` 已表达 CD_R/DVD_R/BD_R 等盘型与容量，策略直接引用即可，无需重复新增字段。
- **备选**：新增独立 `DiscType` 枚举并落库。放弃，原因是与现有 `DiscModel` 语义重复。

### 6. 持久化与接口

- Flyway 新增 `operation_policy` 表：`id`、`name`、`burn_mode`、`clean_mode`、`migrate_mode`、`disc_model`、`enabled`、`create_time`、`update_time`。
- 复用现有 `disc.model` 作为光盘类型，不新增 `disc_type` 列。
- 新增 `OperationPolicyPO`/Mapper/Converter/Repository。
- 新增 `PolicyQueryController`：`GET /api/policies`、`GET /api/policies/{id}`、`POST /api/policies`、`PUT /api/policies/{id}`（含启用/停用）。

## Risks / Trade-offs

- **[自动触发与手动重复]** → 决策服务按模式门控，定时巡检只处理满足条件且尚无有效任务的目标，保持幂等。
- **[策略切换与进行中任务]** → 策略只影响“是否触发新任务”，已创建任务继续执行，不在中途变更。
- **[光盘类型匹配依赖 Disc 字段]** → 旧数据为空不参与过滤，接真实设备后回填类型。
- **[单一启用策略无法满足多设备差异化]** → 后续引入 `scope`（设备/盘库）字段；本次先按单策略。

## Migration Plan

1. 新增 Flyway 迁移：`operation_policy` 表（复用 `disc.model` 作为光盘类型）。
2. 新增策略聚合、枚举、Repository、Converter、PO。
3. 新增 `OperationPolicyDecider` 与策略查询/更新用例。
4. 在满盘刻录、定时巡检、刻录后清理等触发点接入决策服务。
5. 新增策略查询/更新端点。
6. 回滚：移除策略表/列用单独回滚迁移，关闭决策服务即可恢复“全手动”行为。

## Open Questions

- 定时策略的时间表达式如何配置：固定 `cron` 字段还是每次触发间隔，需业务确认。
- `DiscType` 的具体枚举值（BD25/BD50/DVD/CD 等）需与现场盘型对齐。
- 是否需要按设备/盘库维护多套策略，本次先按单一启用策略实现。
