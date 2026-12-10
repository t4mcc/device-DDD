## Why

设备页的 MOVE 任务目前只能表达“光盘 + 目标光驱”：`MoveSpec(discId, driveId)`，源位置隐含为当前槽位或光盘的原盘匣。它无法把光盘移到任意盘匣槽位，也没有 vale 那样的移盘流程生命周期——流程先持久化、成功/失败分别收敛、流程记录真实源/目标。结果是一次移盘失败可能只改了任务状态，流程记录与光盘位置对不上。本次只对齐目标位置与流程收敛，不引入自动重试。

## What Changes

- 移盘任务改为**显式目标位置**：`MoveTarget` 只有两种形态——`SLOT(magazineId, slotIndex)` 或 `DRIVE(driveId)`；源位置从光盘当前所在位置推导。
- `MoveSpec` 改为 `(discId, MoveTarget target)`，不再实现 `DiscDriveSpec`；补充源/目标相同直接完成、跨设备与未知位置拒绝。
- 复用已有但未被调用的 `DiscMoveDomainService.moveDiscFromSlotToSlot`，移盘覆盖：
  - 盘匣槽位 → 盘匣槽位
  - 盘匣槽位 → 光驱
  - 光驱 → 盘匣槽位
  - 光驱 → 光驱、机械手携带中、位置未知：返回可读失败原因
- `MoveProcessManager` 接管流程生命周期：
  - 创建移动前先持久化 `RUNNING` 流程；
  - 成功：流程完成 + 任务完成；
  - 失败：流程登记失败，任务按现有终态策略失败；
  - 源位置等于目标位置：不执行硬件，直接完成任务。
- 本变更**不做自动重试**，也不新增位置未知/转人工流程；失败后由现有 `TaskTerminationPolicy` 收敛。
- `MoveProcessSpec` 保存结构化的源/目标位置，流程表 `process.spec` 可还原本次移动的真实端点。
- **BREAKING（任务参数）**：MOVE 的 `TaskSpec` JSON 从 `{discId, driveId}` 变为带目标类型与目标引用的结构；旧数据按 `driveId` 兼容解析。
- 移盘请求新增可选 `targetMagazineId`、`targetSlotIndex`；`targetDriveId` 保留，两者都不传时按原行为回退到“目标光驱或光驱还盘”。
- 移除空实现的 `MovePositionService`：位置更新仍由领域服务完成。
- 更新 `AGENTS.md` 中“MOVE 不使用 ProcessInstance”的旧规则，改为“MOVE 使用持久化移盘流程记录源/目标与生命周期”。
- 不引入翻盘器/盘面翻转：device-job 没有翻盘器，vale 的 FLIP 编排不适用。

## Capabilities

### New Capabilities

- `move-task-targeting`: 移盘任务的源/目标位置解析、目标形态校验、同位置短路与非法移动拒绝。
- `move-process-lifecycle`: 移盘流程的持久化、成功/失败收敛与流程端点记录。

### Modified Capabilities

<!-- openspec/specs/ 没有已归档的移盘主规格；本变更新增两个移盘能力。 -->

## Impact

- `device-job-domain`：`MoveSpec`、新增 `MoveTarget`、`DiscDriveSpec` permits、`MoveProcessSpec`、`TaskFactory.createMove`。
- `device-job-case`：`MoveTaskCreationStrategy`、`TaskResourceResolver.resolveMove`、`MoveTaskHandler`、`MoveProcessManager`、删除 `MovePositionService`。
- `device-job-type`：`MoveTaskRequest` 增加目标槽位字段；任务参数视图同步展示目标类型。
- `device-job-infrastructure`：`TaskSpecCodec` 与 `ProcessSpecCodec` 支持新的移盘目标/位置。
- `device-job-trigger`：`POST /api/tasks/move` 接受可选目标槽位；旧请求不变。
- `device-job-ui`：`MoveTaskParams` 增加可选目标槽位；现有“回迁/移盘到光驱”保持可用。
- `AGENTS.md`：修正 MOVE 的流程持久化规则。
- 验证：后端 `clean compile`；移盘到槽位/光驱的用例测试；接口冒烟；OpenSpec 校验。
