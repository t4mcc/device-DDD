## Why

上一个变更把 `column/layer/slot/discIndex` 加进了 `/api/tasks/**` 的任务请求 DTO。但这些都是对外的公开 API，外部调用方只持有 `discId`/`magazineId`/`driveId`，并不知道滚筒的物理坐标；把坐标塞进公开契约会让合作方绑定设备几何，也出现“ID 与坐标”两套寻址方式。

## What Changes

- **恢复公开任务 API 为纯 ID 契约**：`Open/CloseMagazine`、`Pick`、`Move`、`Burn`、`Scan`、`Migrate` 请求 DTO 移除 `column/layer/slot/discIndex`，只保留资源 ID。
- **新增 UI 专用命令 API**：`/api/ui/tasks/**`，接收 UI 的“位置意图”，由后端解析成 `magazineId`/`discId` 后复用现有创建任务用例；该接口只服务内置 UI，不作为对外契约。
- UI `taskControl.ts` 改为调用 `/api/ui/tasks/**`，继续发送位置，不计算资源 ID。
- 公开 `TaskController` 不再组装位置字段；`TaskResourceResolver` 保留给 UI 命令和内部调用。
- **BREAKING**：公开任务请求不再接受位置字段（撤销上一个变更刚加入的字段），恢复到原有的 ID-only JSON 结构。
- 明确两个 API 边界：公开 API 用 ID 寻址，UI API 用位置寻址，后端统一解析与校验。

## Capabilities

### New Capabilities

- `public-task-api-id-only`: 对外任务接口只接受资源 ID，不暴露设备物理坐标。
- `ui-task-intent-api`: 内置 UI 的位置意图接口，由后端解析、校验并复用任务创建流程。

### Modified Capabilities

<!-- openspec/specs/ 当前为空，无既有主规格需要修改 -->

## Impact

- `device-job-type`：公开任务请求 DTO 恢复 ID-only；新增 `dto/task/ui` 下的 UI 请求 DTO。
- `device-job-trigger`：`TaskController` 恢复 ID 映射；新增 `UiTaskController`（`/api/ui/tasks`）。
- `device-job-case`：`TaskResourceResolver` 仅供 UI/内部位置意图使用；公开路径直接使用显式 ID。
- `device-job-ui`：`api/modules/taskControl.ts` 改调 UI 接口，请求类型拆分。
- 测试：公开 API 不出现坐标字段；UI API 位置解析、显式 ID 校验、非法位置报错。
