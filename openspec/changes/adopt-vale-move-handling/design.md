## Context

当前 MOVE 链路：

- `MoveSpec(discId, driveId)` 只能表达“移到光驱”；源位置隐含为光盘当前槽位，光驱还盘时目标隐含为原盘匣（`homeLocation`）。
- `MoveTaskHandler` 只处理 `SlotToDrive` 与 `DriveToSlot`；`DiscMoveDomainService.moveDiscFromSlotToSlot` 已存在但从未被调用。
- `MoveProcessManager.start` 先创建流程、同步执行硬件、再按任务状态回写流程；失败时由 `TaskTerminationPolicy` 直接收敛任务，流程状态可能停在 RUNNING。
- `MovePositionService` 是空实现。
- `Process` 注释明确“本次仅透传，不引入自动重试”，`ProcessRepository` 只能判断流程是否存在，无法按任务取回流程。

`vale` 的移盘处理：

- 任务规格表达目标存储位置（抽片/光驱/翻盘器），源位置从光盘当前位置推导。
- 源=目标直接完成任务。
- 流程先持久化 RUNNING，再由执行器发布移动命令；成功/失败通过回执收敛。
- 失败且源位置仍有盘时重试一次；源位置已无盘时标记位置未知并转人工。
- 可选翻盘：到翻盘器 → 翻盘 → 到光驱。

device-job 没有翻盘器与盘面翻转；本次只对齐“目标位置 + 流程持久化 + 成功/失败收敛”，**不采用自动重试**。

## Goals / Non-Goals

**Goals:**

- MOVE 支持显式目标：任意盘匣槽位或光驱；源位置由光盘当前位置推导。
- 复用 `DiscMoveDomainService` 的三条方向：槽位→槽位、槽位→光驱、光驱→槽位。
- 源=目标短路完成，不产生硬件动作。
- 移盘流程先持久化，再执行；成功、失败状态明确。
- 失败后由现有 `TaskTerminationPolicy` 收敛任务，不自动重试。
- 移除空实现的 `MovePositionService`。

**Non-Goals:**

- 不引入翻盘器、盘面翻转、FLIP 流程；device-job 没有该部件。
- 不支持光驱→光驱直移；一次只有一只手，光驱间移动需要人工或经槽位。
- **不做自动重试，也不新增“位置未知/转人工”流程**；失败统一按任务终态收敛。
- 不改为 MQ 异步回执模型：`DeviceExecution` 仍是同步端口，流程在应用层同步收敛。
- 不在设备页新增“移盘到槽位”入口；本次只打通任务 API 与后端处理，现有“还盘/移盘到光驱”保持可用。

## Decisions

### 1. `MoveTarget` 值对象与 `MoveSpec`

新增领域 VO：

```java
public sealed interface MoveTarget permits MoveTarget.ToSlot, MoveTarget.ToDrive {
    record ToSlot(MagazineId magazineId, int slotIndex) implements MoveTarget {}
    record ToDrive(DriveId driveId) implements MoveTarget {}
}
```

`MoveSpec` 改为：

```java
public record MoveSpec(DiscId discId, MoveTarget target) implements TaskSpec {
    // discId 必填；target 必填
    // type() = MOVE
}
```

- `MoveSpec` 不再实现 `DiscDriveSpec`，从 `DiscDriveSpec` 的 permits 中移除。
- `TaskFactory.createMove(taskId, discId, target)`。
- `MoveTarget` 校验：`slotIndex >= 1`；`magazineId/driveId` 非空。
- 选 sealed interface 而不是复用 `DiscLocation`：`DiscLocation` 还包含 `Carried`，而目标不可能是机械手携带中；用独立 VO 让非法目标不可表达。

### 2. 创建期解析与校验

`TaskResourceResolver.resolveMove`：

- 有 `magazineId + targetSlot`：目标为槽位。
  - 盘匣存在且属于当前设备；
  - `1 <= targetSlot <= device.slotsPerMagazine`；
  - 目标槽位为空，或已被同一张光盘占用；
  - 未传 `discId` 时无法推断源盘，要求必填。
- 只有 `driveId`：目标为光驱；`discId` 为空时保持现有行为——从光驱取盘并回原盘匣（兼容旧“还盘”调用）。
- 两者都没有：拒绝并提示“移盘必须指定目标盘匣槽位或目标光驱”。
- 跨设备：盘匣、光驱、光盘、任务设备必须一致。

### 3. `MoveTaskHandler` 按源/目标方向分发

`MoveTaskHandler.handle(Task task, Process process)`：

- 从 `process.spec()` 读取源/目标（执行期以流程记录为准，避免任务规格被并发修改）。
- 源：
  - `InMagazineSlot` + 目标 `ToSlot` → `DiscMoveContext.SlotToSlot`
  - `InMagazineSlot` + 目标 `ToDrive` → `SlotToDrive`
  - `InDrive` + 目标 `ToSlot` → `DriveToSlot`
  - `InDrive` + 目标 `ToDrive`（不同光驱）→ 失败 `MOVE_DRIVE_TO_DRIVE_UNSUPPORTED`
  - `Carried` / 其他 → 失败 `DISC_LOCATION_UNKNOWN`
- 执行前再校验目标槽位为空（创建后可能被其他任务占用），占用则 `TARGET_SLOT_OCCUPIED`。
- 保存领域服务返回的全部聚合与事件；处理器只返回 `DiscMoveResult`，不再直接置任务终态。

### 4. 流程生命周期由 `MoveProcessManager` 负责

```text
start(task)
  ├─ 解析 disc/source/target
  ├─ source == target → 任务完成（不建流程）
  ├─ 创建并保存 RUNNING 流程（记录真实 source/target）
  ├─ 执行 MoveTaskHandler
  ├─ 成功 → 流程 COMPLETED + 任务 SUCCESS
  └─ 失败 → 流程 FAILED + 任务按现有终态策略失败
```

- 不做自动重试：失败后直接走 `TaskTerminationPolicy.onFailure`，沿用现有资源释放与异常盘处理。
- 不引入 `attemptCount` 重试语义，`Process` 保持现有工厂方法即可。
- 失败时已由领域服务保存的聚合状态保留，不在本变更中判定“位置未知/转人工”。

### 5. 流程规格保存真实端点

`MoveProcessSpec` 改为：

```java
record MoveProcessSpec(DiscId discId, DeviceId deviceId,
                       DiscLocation source, DiscLocation target) implements ProcessSpec
```

- 只允许存储位置：`InMagazineSlot` / `InDrive`；`Carried` 不写入流程规格。
- `ProcessSpecCodec` 编码：

```json
{"type":"MOVE","discId":"...","deviceId":"...",
 "source":{"type":"SLOT","magazineId":"...","slotIndex":1},
 "target":{"type":"DRIVE","driveId":"..."}}
```

- 解码兼容旧的 `sourceLocation`/`targetLocation` 字符串：解析失败时流程规格为空，流程仍可读取。

### 6. 仓储

`ProcessRepository` 保持现有 `existsByTaskId` / `hasRunning` / `save`，本次**不新增**按任务取回流程的方法：
- 不自动重试，不需要读取历史尝试次数。
- 启动恢复仍由现有调度与 `existsByTaskId` 行为决定，不在本变更扩大范围。

### 7. 删除空实现

`MovePositionService` 无实际逻辑，位置更新已由领域服务完成；删除该类与引用，避免误导。

### 8. AGENTS 规则修正

`AGENTS.md` 当前写“MOVE does not use ProcessInstance”。实现后改为：

> MOVE uses a persisted move process to record source/target and lifecycle. Failures converge through the task termination policy; there is no automatic retry.

## Risks / Trade-offs

- **[持久化格式变更]** MOVE 的 `TaskSpec` JSON 结构变化 → 编解码兼容旧 `driveId` 形式；升级前已排队的任务按旧格式解析。
- **[失败不重试]** 移盘失败后任务直接失败 → 与现有终态策略一致；是否重试或转人工留待后续单独设计。
- **[同时占用目标槽位]** 创建时校验、执行前再校验 → 仍可能与人工操作竞争；执行失败按 MOVE_FAILED 收敛。
- **[流程表增加 MOVE 记录]** 与旧 AGENTS 规则冲突 → 明确更新规则，流程表统一承载所有长流程。
- **[同步执行无回执]** 应用在硬件动作中途崩溃时无法知道真实进度 → 本变更不处理悬挂流程，保持现状。
- **[不支持光驱直移/翻盘]** 与 vale 有差距 → 记录为非目标；设备没有翻盘器，光驱直移无实际场景。

## Migration Plan

1. 新增 `MoveTarget`、重塑 `MoveSpec`，更新 `TaskFactory`、创建策略与编解码（兼容旧格式）。
2. 改造 `MoveTaskHandler` 与 `MoveProcessManager`，只做成功/失败收敛，不加入重试。
3. 扩展 `MoveProcessSpec` 与 `ProcessSpecCodec`。
4. 更新 `MoveTaskRequest` 与控制器映射。
5. 更新 `AGENTS.md`。
6. 后端 `clean compile`；补移盘用例测试；接口冒烟。
7. 回滚：恢复 `MoveSpec(discId, driveId)` 与旧的同步收敛逻辑；流程表保留 MOVE 记录但不影响旧代码。

## Open Questions

- 目标槽位是否允许指定“同一盘匣内的任意空槽”，还是只允许当前层的空槽？当前按任意空槽处理。
- 移盘到槽位是否需要在设备页提供入口？本次只打通 API。
