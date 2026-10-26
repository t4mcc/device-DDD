## Why

当前同时维护写侧聚合 PO（`device/drive/magazine/disc/task`）和多套读侧 `*_view` 表（`robot_arm_view`、`drum_view`、`magazine_view`、`disc_location_view`、`device_position_view`、`task_status_view`、`alarm_view`）。读模型需要额外监听器写投影，容易出现写表与视图不一致，也会为了查询去改 PO 结构。

按推荐起步方式：只保留写侧 PO 表，读侧直接查询 PO（必要时联查 `process_instance`），由应用层组装 DTO；PO 字段只按聚合/实体设计，不为读侧改结构。

## What Changes

- 删除读模型表与代码：`robot_arm_view`、`drum_view`、`magazine_view`、`disc_location_view`、`device_position_view`、`task_status_view`，以及对应 `*ViewPO`、Mapper、Service、Listener。
- `DeviceStatusQueryService` 改为查询 `device`/`drive`/`magazine`/`disc` PO，并在应用层组装 `DeviceStatusVO`（转筒、机械手、光驱、盘匣、槽位）。
- `DeviceProvisionAdapter` 只写 `device/drive/magazine/disc`，不再播种视图；`DeviceLifecycleAdapter` 只删除聚合表，不再级联视图。
- 告警：`AlarmViewPO`/`alarm_view` 改为写侧 `AlarmPO`/`alarm` 表，保留告警写入；不再作为读模型投影。
- `task_status_view` 删除；任务状态读取直接使用 `TaskPO`，需要当前步骤时联查 `ProcessInstancePO`（当前没有读取接口依赖，后续按需组装）。
- PO 字段保持写模型语义，不为读侧新增冗余字段；缺失的展示字段在组装层推导或暂不返回。
- **BREAKING**（内部）：依赖视图表的查询实现和投影监听器全部移除；对外 HTTP/WS DTO 结构尽量保持不变。

## Capabilities

### New Capabilities

- `read-model-from-write-pos`: 读侧直接查询写侧 PO，并在应用层组装 DTO。
- `remove-view-projections`: 移除读模型表、投影监听器及对应 DAO。

### Modified Capabilities

<!-- openspec/specs/ 当前为空，无既有主规格需要修改 -->

## Impact

- `device-job-type`：删除 `*ViewPO`；`AlarmViewPO` 改为 `AlarmPO`。
- `device-job-infrastructure`：删除 7 个 View Mapper/Service/Impl/Listener；重写 `DeviceStatusQueryService`；精简 `DeviceProvisionAdapter`/`DeviceLifecycleAdapter`。
- `device-job-case`：告警确认/服务适配 `AlarmPO`；任务状态读取从 `TaskStatusView` 改为 `TaskPO`（如需要）。
- `device-job-app`：新增/调整迁移，删除视图表并创建 `alarm` 表。
- 测试：读侧 DTO 组装、设备快照、任务/告警持久化；确认无视图表依赖。
