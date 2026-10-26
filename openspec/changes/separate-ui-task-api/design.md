## Context

`remove-ui-task-logic` 为了让 UI 不计算资源 ID，把 `column/layer/slot/discIndex` 加进了 `org.dxy.type.dto.task` 的任务请求，并让 `/api/tasks/**` 直接接收位置。但 `/api/tasks/**` 同时是对外契约：外部调用方只持有 `discId`/`magazineId`/`driveId`，不应该知道设备的物理坐标。

当前后端已有 `TaskResourceResolver`（位置→资源 ID）和按设备串行的 `TaskScheduler`；需要做的是把“公开契约”和“UI 入口”拆开，而不是再复制一套任务逻辑。

## Goals / Non-Goals

**Goals:**

- `/api/tasks/**` 恢复为 ID-only 契约，不再出现物理坐标字段。
- 为内置 UI 提供 `/api/ui/tasks/**` 位置意图接口，由后端解析、校验并复用同一创建用例。
- UI 继续不计算 `discId`/`magazineId`，也不被公开契约的 ID 约束。
- 保持任务生命周期、调度、WebSocket 状态推送不变。

**Non-Goals:**

- 不改变 `TaskScheduler`、任务状态机或物理动作流程。
- 不新增鉴权或多租户；UI 接口的访问边界由部署/网关负责。
- 不恢复“UI 直接调公开 ID 接口”的旧交互。
- 不设计公开 API 的坐标寻址能力。

## Decisions

### 1. 两个控制器、两个 DTO 包

- 公开：`TaskController` + `org.dxy.type.dto.task.*`，只接受资源 ID。
- UI：新增 `UiTaskController` + `org.dxy.type.dto.task.ui.*`，接受位置意图。
- 路径：公开保持 `/api/tasks/**`，UI 使用 `/api/ui/tasks/**`，子路径与任务类型一一对应。

备选方案是继续在公开 DTO 中保留可选位置字段，但那正是本次要撤销的耦合；另一个方案是让 UI 先调查询接口解析 ID，再把解析步骤放回 UI，同样违背“UI 无逻辑”。

### 2. 公开请求恢复为 ID-only

| 任务 | 公开请求 |
|------|----------|
| Open/Close Magazine | `deviceId, magazineId` |
| Pick Disc | `deviceId, discId` |
| Move / Burn / Scan / Migrate | `discId, targetDriveId` |
| Place Disc（交盘/还盘） | `deviceId, discId, driveId(可选)`；`driveId` 为空时按光盘原位归还 |

`PlaceDiscTaskRequest` 不再接受 `targetColumn/Layer/Slot/DiscIndex`。若将来需要指定非原位槽位，应使用 `magazineId + slotIndex` 这类 ID，而不是坐标。

### 3. UI 请求保留位置意图

| 任务 | UI 请求 |
|------|----------|
| Open/Close Magazine | `deviceId, column, layer, slot` |
| Pick Disc | `deviceId, column, layer, slot, discIndex` |
| Move / Burn / Scan / Migrate | `column, layer, slot, discIndex, targetDriveId` |
| Place Disc | `deviceId, targetType, driveId?(DRIVE)`；`SLOT` 由后端取携带盘片原位 |

UI DTO 不复用公开 DTO，避免以后公开契约变化反向影响 UI。

### 4. 解析与校验仍由后端统一完成

`UiTaskController` 把 UI 请求映射成 `CreateTaskCommand`（带 `sourceLocation`），`CreateTaskUseCaseImpl` 继续调用 `TaskResourceResolver`：
- 位置 → `MagazineRepository.findByCoordinate` / `DiscRepository.findByPosition`
- 显式 ID → 直接校验存在
- 设备未激活、资源不存在、无携带盘片 → 明确失败

公开控制器不设置 `sourceLocation`，因此公开路径只走显式 ID 校验。两条路径共用 `CreateTaskUseCase`、`TaskScheduler` 和事件推送。

### 5. UI 客户端切换路径

`device-job-ui/src/api/modules/taskControl.ts` 的全部创建任务接口改为 `/api/ui/tasks/...`；查询、取消、告警等仍走原路径。请求类型拆成 UI 专用类型，不再把位置字段塞进公开类型定义。

## Risks / Trade-offs

- 两个控制器存在映射重复 → 抽出共享的 command 组装方法，禁止复制校验逻辑。
- `/api/ui/tasks/**` 暴露在公网会被滥用 → 依赖部署层限制；文档明确“仅内置 UI 使用”。
- 公开 `PlaceDiscTaskRequest` 移除坐标属于 **BREAKING** → 上一个变更尚未发布，外部没有实际消费者；若已有调用方，需要改为传 `discId` 并接受原位归还。
- UI 与公开 DTO 拆分后字段可能漂移 → 各自的契约测试覆盖必填字段和解析结果。

## Migration Plan

1. 后端先发布：公开 DTO 恢复 ID-only，新增 UI 控制器与 DTO；旧 UI 仍调用 `/api/tasks/**`，但不能再传位置。
2. 前端随后发布：`taskControl.ts` 切到 `/api/ui/tasks/**`。
3. 回滚前端即可恢复到 ID 接口；后端同时保留两套入口，无需回滚数据。
4. 若外部调用方曾使用位置字段，迁移为只传资源 ID；还盘改为 `discId` + 原位。

## Open Questions

- `/api/ui/tasks/**` 是否需要网关白名单或仅内网监听。
- 公开 API 是否需要显式拒绝未知字段（当前 Jackson 默认忽略），以更早暴露错误调用。
