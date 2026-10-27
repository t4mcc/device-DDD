## ADDED Requirements

### Requirement: 设备列表只返回摘要

系统 SHALL 让 `GET /api/devices` 只返回设备摘要（`deviceId/deviceName/model/status/activated`），不得包含光驱、机械手、盘匣、槽位或光盘数据；`deviceName` 用于 Tab 标签。

#### Scenario: 查询设备列表

- **WHEN** 调用 `GET /api/devices`
- **THEN** 每项只包含设备标识和摘要字段

#### Scenario: 多设备

- **WHEN** 存在多台设备
- **THEN** 列表响应大小与设备数量线性相关，不随盘匣/光盘数量膨胀

#### Scenario: 无设备

- **WHEN** 没有设备
- **THEN** 返回空列表

### Requirement: 列表保持轻量

系统 SHALL 直接从 `device` PO 映射摘要，不查询 drive/magazine/disc/process 表。

#### Scenario: 列表查询

- **WHEN** 读取设备列表
- **THEN** 只访问 `device` 表
