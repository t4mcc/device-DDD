## ADDED Requirements

### Requirement: 按 ID 查询设备详情

系统 SHALL 提供 `GET /api/devices/{deviceId}`，返回该设备的完整 `DeviceStatusVO`：设备摘要、转筒、机械手、光驱列表、盘匣槽位。

#### Scenario: 查询存在设备

- **WHEN** 调用 `GET /api/devices/1`
- **THEN** 返回设备 1 的 drives/robots/magazines 与布局

#### Scenario: 设备不存在

- **WHEN** 请求不存在的设备 ID
- **THEN** 返回空/失败结果，不返回其他设备数据

#### Scenario: 只查当前设备

- **WHEN** 查询某台设备详情
- **THEN** 光驱/盘匣/光盘均按该 `deviceId` 过滤

### Requirement: 详情读取写侧 PO

系统 SHALL 从 `device/drive/magazine/disc` 写侧 PO 组装详情，不依赖读模型视图表。

#### Scenario: 详情组装

- **WHEN** 读取设备详情
- **THEN** 由应用层把 PO 映射为 DTO
