## ADDED Requirements

### Requirement: 删除读模型视图表

系统 SHALL 删除 `robot_arm_view`、`drum_view`、`magazine_view`、`disc_location_view`、`device_position_view`、`task_status_view` 及其 PO、Mapper、Service 和投影监听器。

#### Scenario: 查询依赖检查

- **WHEN** 编译/运行应用
- **THEN** 不存在对上述视图 PO/Service 的引用

#### Scenario: 数据库迁移

- **WHEN** 执行迁移
- **THEN** 上述视图表被删除，写侧表保留

### Requirement: 建档与删除不写视图

系统 SHALL 让 `DeviceProvisionAdapter` 只写 `device/drive/magazine/disc`，让 `DeviceLifecycleAdapter` 只删除这些聚合表；不得再维护视图数据。

#### Scenario: 添加设备

- **WHEN** 新设备建档完成
- **THEN** 只有聚合表新增数据，没有视图表写入

#### Scenario: 删除设备

- **WHEN** 删除设备
- **THEN** 只清理设备级聚合表，不执行视图清理

### Requirement: 告警改为写侧 PO

系统 SHALL 将 `AlarmViewPO`/`alarm_view` 改为写侧 `AlarmPO`/`alarm` 表，保留告警写入与确认，但不再作为独立读模型投影。

#### Scenario: 告警写入

- **WHEN** 产生 `AlarmRaisedEvent` 或掉盘异常
- **THEN** 写入 `alarm` 表

#### Scenario: 告警确认

- **WHEN** 确认告警
- **THEN** 更新 `alarm` 记录的确认状态

### Requirement: 任务状态不再依赖 task_status_view

系统 SHALL 删除 `task_status_view` 与投影监听器；任务状态读取使用 `TaskPO`，需要当前步骤时联查 `ProcessInstancePO`。

#### Scenario: 任务状态

- **WHEN** 读取任务状态
- **THEN** 从 `task` PO 返回状态/错误信息，不查询 `task_status_view`

#### Scenario: 当前步骤

- **WHEN** 需要展示执行步骤
- **THEN** 从 `process_instance` 的当前状态/动作推导
