## Context

`Process` 聚合只保存 `processId`、`taskId`、`ProcessSpec`、`ProcessStatus`、`attemptCount`；Burn/Scan/Move/Fetch/Flip 的业务参数已经由 sealed `ProcessSpec` 表达。持久化侧 `ProcessPO` 仍把参数平铺成 `disc_id`、`drive_id`、`logical_disc_id`、`device_id`、`source_location`、`target_location`、`side`，与任务表此前的问题完全一致。

本变更把 `process` 收敛为“核心字段 + 一份 `spec`”，流程参数由 `ProcessSpec` 的 JSON 表达。

## Goals / Non-Goals

**Goals:**

- `process` 只保留流程身份、任务、类型、状态、尝试次数、`spec` 与审计字段。
- 用 `ProcessSpecCodec` 对 5 种流程规格做完整 JSON 往返。
- 历史流程按 `process_type` 回填到 `spec`，随后删除旧列。
- 流程查询和任务 UI 改为展示流程参数，不再展示流程级光盘/光驱/设备列。
- 不改变流程聚合、manager/executor/handler 和流程状态语义。

**Non-Goals:**

- 不修改 `Process`、`ProcessSpec` 与流程阶段代码。
- 不修改任务表 `task.spec` 的已有设计。
- 不提供按 `spec` 内部字段筛选流程的查询能力。
- 不改变 `process` 的 task/status/type 索引与分页方式。

## Decisions

### 1. `spec` 使用扁平 JSON + 类型判别

`process.spec` 使用 MySQL `JSON` 列：

```json
{"type":"BURN","discId":1,"driveId":2,"logicalDiscId":3}
{"type":"MOVE","discId":1,"deviceId":2,"sourceLocation":"1-2-3-4","targetLocation":"DRIVE:8"}
{"type":"FLIP","discId":1,"side":"B"}
```

ID 直接写数字，不写 `{"value":1}` 嵌套。

`process_type` 列保留，作为流程查询索引与判别字段；`spec.type` 与 `process_type` 应一致。

### 2. `ProcessPO` 只保留核心字段

```text
id, task_id, process_type, spec, status, attempt_count,
create_by, create_time, update_by, update_time, del_flag
```

删除 `disc_id`、`drive_id`、`logical_disc_id`、`device_id`、`source_location`、`target_location`、`side`。

### 3. `ProcessSpecCodec` 负责 5 种流程规格

- `String encode(ProcessSpec spec)`：按类型生成扁平 JSON。
- `ProcessSpec decode(String json, ProcessType type)`：按流程类型还原。
- `ProcessSpecVO toView(String json, String processType)`：生成 `type + params` 视图。

`MoveProcessSpec` 的 `sourceLocation`/`targetLocation` 允许为空，编解码保持可空。

### 4. `ProcessConverter` 不再逐类型拼列

`toPO` 只映射基础字段并编码 `spec`；`toDomain` 按 `processType` 解码。删除所有 `discId(...)`、`driveId(...)`、`sourceLocation` 分支。

### 5. 查询返回流程参数视图

`ProcessVO` 删除 `discId`、`driveId`、`logicalDiscId`、`deviceId`，新增：

- `ProcessSpecVO spec`：`String type` + `Map<String,Object> params`。

`ProcessQueryService` 使用 `ProcessSpecCodec.toView` 组装；按任务查询/排序逻辑不变。

### 6. 任务 UI 展示流程参数

- 任务列表展开的流程表列改为：流程ID、类型、状态、流程参数。
- 任务详情弹窗的流程表同样展示流程参数键值/摘要。
- 不再展示流程级光盘/光驱/设备列。
- 流程参数摘要按类型生成，例如“盘 1 / 驱 2”“层 2 / 槽 3”。

### 7. 分两步迁移

- **V79**：将 `process_record` 重命名为 `process`。
- **V80**：新增 `process.spec JSON`，按 `process_type` 从旧列回填。
- **V81**：删除旧资源/位置列。
- **V82**：补充 `create_by`、`update_by`、`del_flag`，与 `BasePO` 对齐。

回填规则：

| process_type | spec 字段 |
|--------------|-----------|
| BURN | discId, driveId, logicalDiscId |
| SCAN | discId, driveId |
| MOVE | discId, deviceId, sourceLocation, targetLocation |
| FETCH | discId, driveId, logicalDiscId |
| FLIP | discId, side |

## Risks / Trade-offs

- **[JSON 模式演进]** 流程规格字段变化 → 解码按类型穷举，新增字段给默认值。
- **[迁移遗漏类型]** 5 种流程类型逐条回填，并检查 `spec IS NULL`。
- **[删列不可逆]** V79/V80 分离，先验证再删列。
- **[查询不能按资源筛选]** 流程资源 ID 不再作为列 → 本次明确不作为筛选条件；需要时后续加生成列。
- **[UI 展示差异]** 5 种流程参数不同 → 统一“类型 + 键值”展示。

## Migration Plan

1. 新增 `ProcessSpecVO` 与 `ProcessSpecCodec`。
2. 改造 `ProcessPO`、`ProcessConverter`。
3. 新增 V79：把 `process_record` 重命名为 `process`。
4. 新增 V80：加 `spec`、按 `process_type` 回填。
5. 改造 `ProcessQueryService`、`ProcessVO` 与任务 UI 流程表。
6. 验证历史流程可读、任务详情/展开正常。
7. 新增 V81：删除旧资源/位置列。
8. 新增 V82：补充审计字段，使 `process` 与 `BasePO` 对齐。
9. 回滚：V80 后恢复旧列读写；V81 后需从备份恢复旧列。

## Open Questions

- 是否将 `process_type` 也收敛到 `spec.type`？当前保留列以维持 `process_type + status` 索引查询。
- 流程参数是否需要支持筛选/聚合？当前只读展示。
