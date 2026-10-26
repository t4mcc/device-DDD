## Context

当前写侧已有完整聚合 PO：`device`（含转筒/机械手子实体字段与布局）、`drive`、`magazine`、`disc`、`task`、`process_instance`。读侧又维护了 7 张视图表和多套投影监听器。用户推荐的起步方式是：**只保留写侧 PO，读侧直接查 PO，应用层组装 DTO**，不要为了读去改 PO/表结构。

## Goals / Non-Goals

**Goals:**

- 删除设备相关读模型视图与投影监听器，消除双写和漂移。
- `DeviceStatusQueryService` 直接查询写侧 PO 并组装 `DeviceStatusVO`。
- 建档/删除只操作聚合 PO。
- 告警保留持久化，但改为写侧 `AlarmPO`/`alarm`。
- 保持 HTTP/WS 返回结构尽量不变。

**Non-Goals:**

- 不引入新的 CQRS 读模型或 OLAP 查询。
- 不为读侧在 PO 中增加冗余字段。
- 不改变任务调度、PLC、聚合状态机。
- 不新增任务状态查询接口（当前没有依赖 `task_status_view` 的接口）。

## Decisions

### 1. 读侧直接查询写 PO

`DeviceStatusQueryService` 注入写侧 DAO Service：

- `DeviceService` → `DevicePO`（设备摘要、转筒、机械手、布局）
- `DriveService` → `DrivePO`（光驱台账）
- `MagazineService` → `MagazinePO`（盘匣与 `slots`）
- `DiscService` → `DiscPO`（光盘位置）

按 `deviceId` 过滤，内存组装 VO；不执行 SQL join，不做视图表查询。

### 2. PO → DTO 映射

| DTO 字段 | 来源 |
|----------|------|
| deviceId/ip/port/model/status/activated | `DevicePO` |
| drumStatus/currentColumn/layout | `DevicePO` 的 drum/布局字段 |
| robots | `DevicePO.robotStatus/robotCarryingDiscId/robotTarget*`；`zPosition` 由目标字段推导或按写模型返回 |
| drives | `DrivePO`（id 作为 driveId、status/currentDiscId/trayState） |
| magazines | `MagazinePO`（id 作为 magazineId、columnNo/layerNo/openState/slots） |
| discs | `DiscPO`（currentType/currentMagazineId/currentSlotIndex/currentDriveId） |

缺失的展示字段在组装层推导；推导不了就留空，语义变更写入本变更设计，不为读改 PO。

### 3. 删除视图与投影

删除以下对象：

- 表：`robot_arm_view`、`drum_view`、`magazine_view`、`disc_location_view`、`device_position_view`、`task_status_view`
- PO：`RobotArmViewPO`、`DrumViewPO`、`MagazineViewPO`、`DiscLocationViewPO`、`DriveLedgerViewPO`、`TaskStatusViewPO`
- Mapper/Service/Impl 及对应 Listener

`DeviceProvisionAdapter` 不再播种视图；`DeviceLifecycleAdapter` 不再删除视图。

### 4. 告警改为写侧 PO

- `AlarmViewPO` 重命名为 `AlarmPO`，表 `alarm_view` 迁移为 `alarm`。
- `AlarmViewListener` 改为写 `AlarmPO`（可重命名为 `AlarmPersistenceListener`）。
- `AcknowledgeAlarmUseCaseImpl` 更新 `alarm.acknowledged`（当前实现是空操作，一并补上）。
- 对外不提供告警查询接口时，不额外建读模型。

### 5. 任务状态读取

当前没有 Controller/Service 依赖 `TaskStatusViewService`，因此删除 `task_status_view` 与监听器。若后续需要任务步骤，读取 `TaskPO` + `ProcessInstancePO` 组装，不再恢复视图表。

### 6. 迁移

```sql
DROP TABLE IF EXISTS robot_arm_view;
DROP TABLE IF EXISTS drum_view;
DROP TABLE IF EXISTS magazine_view;
DROP TABLE IF EXISTS disc_location_view;
DROP TABLE IF EXISTS device_position_view;
DROP TABLE IF EXISTS task_status_view;
-- alarm_view -> alarm
RENAME TABLE alarm_view TO alarm;
```

写侧表结构不变；不为读侧加列。

## Risks / Trade-offs

- 读侧多次查询（device + drive + magazine + disc）→ 按设备过滤，必要时后续加批量查询/缓存；当前数据量可接受。
- 机械手 `zPosition`、任务当前步骤等视图特有字段无法直接获得 → 组装层推导或留空，需确认 UI 是否依赖。
- 告警表重命名需要数据迁移 → 先 `RENAME TABLE`，保留数据；回滚需反向重命名。
- 删除投影监听器后，若有隐藏消费者依赖视图表 → 通过编译搜索和集成测试确认。
- 写模型状态变更后读侧立即可见，减少投影延迟，但复杂查询需要应用层组合。

## Migration Plan

1. 先改代码：读服务查 PO、删除视图引用、告警改 `AlarmPO`。
2. 发布迁移：删除 6 张视图表，`alarm_view` 重命名为 `alarm`。
3. 验证设备快照、盘匣/光盘/光驱读取、告警写入/确认。
4. 回滚：恢复视图表结构与投影代码（保留写侧数据），或仅回滚应用。

## Open Questions

- UI 是否依赖机械手 `zPosition` 的精确值；若依赖，需要在组装层完整推导。
- 是否需要保留任务步骤查询；若需要，按 `TaskPO` + `ProcessInstancePO` 另做读组装。
