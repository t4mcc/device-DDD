## Context

领域侧 `Task` 只保存 `taskId`、`taskCode`、`TaskSpec`、`TaskStatus`；所有类型专属参数已经在 sealed `TaskSpec` 中表达。持久化侧却仍把参数平铺为多列：`disc_id`、`drive_id`、`magazine_id`、`logical_disc_id`、`target_*`、`file_ids`、`migrate_return_mode`、`device_id`。这导致：

- 新增任务类型必须改表、改 `TaskConverter` 的逐类型分支。
- 任务查询和 UI 把“任务参数”误建模成单一光盘/光驱/设备字段。
- 空列随任务类型增多而膨胀，表结构无法反映领域模型。

本次把 `task` 表收敛为“核心字段 + 一个 `spec`”，任务参数完全由 `TaskSpec` 的 JSON 表达。

## Goals / Non-Goals

**Goals:**

- `task` 表只保留身份、编码、类型、`spec`、状态与错误信息。
- 用 `TaskSpecCodec` 对 17 种 `TaskSpec` 做完整 JSON 往返。
- 历史数据按 `task_type` 回填到 `spec`。
- 任务查询和 UI 改为展示 `spec`，不再展示单个资源 ID。
- 删除旧资源/设备列，后续新增任务类型只扩展规格与编解码，不改表。

**Non-Goals:**

- 不修改 `Task` 聚合、`TaskSpec` 定义和任务创建/调度/执行语义。
- 不修改 `process`：流程记录仍保留执行期的 disc/drive 等事实。
- 不提供按 JSON 内部字段筛选任务的查询能力。
- 不把任务参数拆成多张子表。
- 不在本变更中实现任务参数编辑；任务参数仍由创建入口一次性写入。

## Decisions

### 1. `spec` 使用扁平 JSON + 类型判别

`task.spec` 使用 MySQL `JSON` 列，内容示例：

```json
{"type":"BURN","discId":1,"driveId":2,"logicalDiscId":3}
{"type":"PLACE_DISC","discId":1,"driveId":2,"targetColumn":1,"targetLayer":2,"targetMagazineSlot":3,"targetDiscSlot":4}
{"type":"CLEAN","fileIds":[1,2,3]}
```

ID 直接写数字，不写成 `{"value":1}` 嵌套对象；这样 JSON 可读、SQL 回填简单、UI 直接展示键值。

**备选方案：** Jackson 默认把 `DiscId` 序列化为 `{"value":1}`。放弃：迁移 SQL 和 UI 展示都会多一层无意义嵌套。

### 2. `TaskPO` 只保留核心字段

```text
id, task_type, task_code, spec, status, error_code, error_reason,
create_by, create_time, update_by, update_time, del_flag
```

删除 `magazine_id`、`disc_id`、`drive_id`、`device_id`、`target_*`、`logical_disc_id`、`file_ids`、`migrate_return_mode`。

### 3. `TaskSpecCodec` 负责全部规格映射

新增基础设施组件：

- `String encode(TaskSpec spec)`：按 `spec.type()` 生成扁平 JSON。
- `TaskSpec decode(String json, TaskType taskType)`：按任务类型还原规格。
- `TaskSpecVO toView(String json, String taskType)`：转成 `type + params` 视图。

解码使用 `TaskType` 穷举 switch；新增规格时缺少分支会编译失败。对 `CLEAN` 的 `fileIds` 同时兼容数组与旧逗号字符串，便于迁移。

### 4. `TaskConverter` 不再逐类型拼列

`toPO` 只映射基础字段并调用 `codec.encode(task.getSpec())`；`toDomain` 调用 `codec.decode(po.getSpec(), TaskType.valueOf(po.getTaskType()))`。删除所有 `discId(spec)`、`driveId(spec)`、`targetColumn(spec)` 等分支。

### 5. 任务查询返回 `spec` 视图

`TaskVO` 删除资源字段与 `deviceId`，新增：

- `TaskSpecVO spec`：`String type` + `Map<String,Object> params`。

`TaskQueryService` 用 `codec.toView(...)` 组装。任务列表、详情、流程记录接口分页/汇总逻辑不变。

### 6. UI 用“任务参数”替代资源列

- 列表列改为：任务编码、类型、状态、任务参数、创建时间、操作。
- 任务参数按类型生成短摘要，例如“盘 1 / 驱 2”“层 2 / 槽 3”“文件 3 个”。
- 详情弹窗展示 `spec.type` 与 `params` 的键值表。
- 移除 `deviceId`、`discId`、`driveId` 列。
- 流程记录表仍展示 process 的 disc/drive/device 事实。

### 7. 分两步迁移

- **V77**：新增 `task.spec JSON`，按 `task_type` 从旧列回填；应用切换到 spec 读写，但旧列暂留。
- **V78**：删除旧资源/设备列，最终表只保留 `spec`。

分两步是为了先验证回填与读路径，再执行不可逆删列；回滚时 V77 后仍可用旧列恢复。

回填规则：

| task_type | spec 字段 |
|-----------|-----------|
| BURN | discId, driveId, logicalDiscId |
| SCAN | discId, driveId |
| MIGRATE | discId, driveId, logicalDiscId, returnMode |
| MOVE | discId, driveId |
| OPEN_MAGAZINE / CLOSE_MAGAZINE | magazineId |
| PICK_DISC | discId |
| PLACE_DISC | discId, driveId, targetColumn, targetLayer, targetMagazineSlot, targetDiscSlot |
| EJECT_TRAY / RETRACT_TRAY / CLEAR_DRIVE_FAULT | driveId |
| ROTATE_DRUM | targetColumn |
| MOVE_ROBOT_ARM | targetLayer, targetSlot |
| HOME_DRUM / HOME_ROBOT_ARM / CLEAR_ROBOT_FAULT | 仅 type |
| CLEAN | fileIds |

## Risks / Trade-offs

- **[JSON 模式演进]** 规格字段变化可能破坏旧 JSON → 解码时按字段可选处理；新增字段给默认值，不删除已有字段。
- **[迁移遗漏任务类型]** 某类型未回填 → 迁移按 17 种类型逐条 UPDATE，并用查询校验 `spec IS NULL` 的记录。
- **[CLEAN 文件列表格式]** 旧列是逗号字符串 → codec 兼容字符串与数组，迁移保留原字符串。
- **[删列不可逆]** V78 删除旧列后无法直接回滚数据 → V77 与 V78 分离，先验证再删；备份表或数据库快照由部署流程负责。
- **[查询不能按资源筛选]** `spec` JSON 内部字段不建索引 → 本次明确不作为查询条件；需要时后续加生成列/索引。
- **[UI 展示差异]** 不同类型参数不同 → 统一“类型 + 键值”展示，避免为每种类型写复杂表单。

## Migration Plan

1. 新增 `TaskSpecVO` 与 `TaskSpecCodec`，覆盖 17 种规格。
2. 改造 `TaskPO`、`TaskConverter`，应用切换为 `spec` 读写。
3. 新增 V77：加 `spec`、按类型回填、兼容 CLEAN 文件列表。
4. 改造 `TaskQueryService` 与 `TaskVO`，前端任务页改为参数展示。
5. 验证旧任务可读、列表/详情/流程正常。
6. 新增 V78：删除旧资源/设备列。
7. 回滚：V77 后恢复旧列读写；V78 后需从备份恢复旧列。

## Open Questions

- `spec` 是否需要对外暴露原始 JSON，还是只暴露 `type + params` 视图？当前选择视图，避免前端解析字符串。
- 任务参数是否需要支持编辑或重新下发？当前只读展示。
- 旧任务中 `spec` 为空时，UI 是否显示“参数缺失”？当前显示空。
