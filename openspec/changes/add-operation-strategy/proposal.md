# Proposal

## Why

当前系统只有一套写死的生产规则：逻辑盘满后由 `LogicalDiscBurnCoordinator` 自动创建 BURN，清理只能手动创建 CLEAN，MIGRATE 流程固定“回迁后还盘”。同一设备的不同盘匣无法使用不同光盘型号、刻录模式、清理模式和回迁还盘模式，也无法让操作人员按产线或客户配置生产策略。

引入可配置的 `OperationStrategy`，让 BURN、CLEAN、MIGRATE 按策略执行，并让在途逻辑盘在创建时快照策略，避免策略修改影响已经开始的业务。

## What Changes

- 新增 `OperationStrategy` 聚合，绑定一个设备并固定一个 `DiscModel`；创建时必须至少绑定一个盘匣，策略创建后立即可用，没有启用/停用状态。
- `OperationStrategy` 持有 `Set<MagazineId>`，表达策略与盘匣的多对多关系；一个盘匣可被多个策略绑定。
- 策略包含三组业务配置：
  - `BurnPolicy`：`MANUAL / ON_FULL / SCHEDULED`，定时模式使用 cron。
  - `CleanPolicy`：`MANUAL / AFTER_BURN / SCHEDULED`，定时模式使用 cron。
  - `MigratePolicy`：`RETURN_DISC / KEEP_DISC`，控制回迁完成后是否还盘。
- 逻辑盘创建时快照策略关键字段：`strategyId`、`deviceId`、`discModel`、目标容量、各业务模式。策略修改只影响新逻辑盘。
- 逻辑盘目标容量由策略型号推导：直接使用 `discModel.usableCapacity`，不再使用全局 `physical-capacity-bytes` 作为满盘口径。
- 满盘刻录和定时刻录只从策略设备下、当前绑定的盘匣列表、固定型号中选择业务可用的物理光盘。
- 自动清理与设备任务解耦：BURN 成功后按 `CleanPolicy` 向上层文件系统发起异步清理请求；不再为自动清理创建占用设备串行队列的 CLEAN 任务。手动清理入口保留。**BREAKING**：自动 CLEAN 的执行语义改变。
- MIGRATE 增加“不还盘”分支：批次完成后光盘保留在光驱，后续回迁复用；需要还盘时仍通过现有 MOVE/人工还盘完成。**BREAKING**：MIGRATE 不再总是归还光盘。
- cron 采用 `nextRunAt + 巡检` 的方式，不在运行期动态注册 Spring 定时器。
- 明确文件到策略的路由：每个逻辑盘只能归属一个策略，文件入盘必须能确定 `strategyId`（MQ 消息携带或按策略独立队列，具体在 design 中定稿）。**BREAKING**：文件入盘契约需要携带策略上下文。

## Capabilities

### New Capabilities

- `operation-strategy`: 策略聚合、固定光盘型号、多盘匣绑定关系、三类业务模式、cron 配置与逻辑盘快照规则。
- `strategy-burn-orchestration`: 手动/满盘/定时刻录模式，以及按策略设备、绑定盘匣列表、型号选择物理光盘。
- `strategy-cleanup-orchestration`: 手动/刻录后/定时清理模式，以及异步文件系统清理请求和文件归档状态衔接。
- `strategy-migration-orchestration`: 回迁还盘与不还盘两种执行语义，包括光驱占用、批次复用和人工还盘。

### Modified Capabilities

<!-- openspec/specs/ 当前为空；本次新增能力，无既有主规格需要修改。 -->

## Impact

- `device-job-domain`：新增 `OperationStrategy` 聚合、策略值对象/枚举、策略快照；扩展 `LogicalDisc`、`MigrateSpec` 或迁移流程上下文。
- `device-job-case`：新增策略 UseCase/Repository 端口、策略解析、cron 巡检、策略驱动的 BURN/CLEAN/MIGRATE 协调器；替换满盘容量与选盘规则。
- `device-job-infrastructure`：新增策略 PO/Mapper/Converter/Repository；新增异步清理适配器；策略查询与选盘查询。
- `device-job-trigger`：新增策略配置接口；可能扩展 MQ 文件消息或任务请求以携带 `strategyId`。
- `device-job-app`：新增 Flyway 迁移；注册策略巡检任务。
- `device-job-ui`：后续需要策略配置页面；本次可先提供后端能力。
- 兼容性：自动 CLEAN、MIGRATE 还盘行为、逻辑盘容量口径和文件入盘契约均有 **BREAKING** 变化，需要迁移或显式配置。
