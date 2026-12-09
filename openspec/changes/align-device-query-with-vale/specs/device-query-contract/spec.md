## ADDED Requirements

### Requirement: 设备查询通过用例返回统一结果

设备查询 SHALL 经由 `QueryDeviceUseCase` 返回 `CommonDto`，HTTP 控制器 SHALL 把成功结果映射为 `R.ok(data)`、失败结果映射为 `R.fail(msg)`。

#### Scenario: 查询成功

- **WHEN** 控制器调用查询用例且 `CommonDto.success` 为 true
- **THEN** HTTP 响应为 `R`，`code = 0`，`data` 为用例返回的业务数据

#### Scenario: 查询失败

- **WHEN** 控制器调用查询用例且 `CommonDto.success` 为 false
- **THEN** HTTP 响应为 `R`，`code != 0`，`msg` 为用例给出的可读原因
- **AND** 控制器不抛业务异常

### Requirement: 设备列表只返回摘要

`GET /api/devices` SHALL 返回设备摘要列表，每项包含设备标识、名称、型号、连接状态与激活状态，MUST NOT 包含盘匣、槽位、光驱、机械手或光盘。

#### Scenario: 有设备

- **WHEN** 数据库存在 2 台设备
- **THEN** 返回 2 个摘要项
- **AND** 响应中不存在 `columns`、`drives`、`robot` 字段

#### Scenario: 没有设备

- **WHEN** 数据库没有设备
- **THEN** 返回成功与空列表

### Requirement: 设备详情按物理层级返回

`GET /api/devices/{deviceId}` SHALL 返回 `DeviceDetailVO`：拓扑参数、转筒状态、当前列、盘匣总数、光盘总数、`columns → layers → magazines`、光驱与机械手。每个盘匣 SHALL 包含层内序号、全局序号、槽位总数、占用数与开合状态，MUST NOT 内嵌槽位明细。

#### Scenario: 查询存在的设备

- **WHEN** 设备存在且配置为 6 列、15 层、每层 5 个盘匣、每匣 12 个槽位
- **THEN** 详情返回 6 个列节点
- **AND** 每个列节点返回 15 个层节点
- **AND** 每个层节点返回 5 个盘匣节点
- **AND** 每个盘匣节点包含 `slotCount = 12`、`occupiedCount`、`openState`
- **AND** 盘匣节点不包含槽位数组

#### Scenario: 盘匣序号稳定

- **WHEN** 同一层存在 5 个盘匣
- **THEN** 盘匣序号为 1..5
- **AND** 序号由后端返回，不依赖前端排序结果

#### Scenario: 设备不存在

- **WHEN** 请求的设备标识不存在
- **THEN** 返回失败结果与可读提示
- **AND** 不返回空详情

### Requirement: 盘匣槽位按需查询

`GET /api/magazines/{magazineId}/slots` SHALL 返回该盘匣的槽位列表，槽位按位置升序；有盘槽位 SHALL 内嵌光盘标识、编码、型号、朝上盘面与盘面列表，空槽位 SHALL 返回 `disc = null` 与 `state = EMPTY`。

#### Scenario: 查询有盘盘匣

- **WHEN** 盘匣的 1 号槽位有盘、2 号槽位为空
- **THEN** 返回 12 个槽位
- **AND** 1 号槽位 `state = OCCUPIED` 且包含光盘
- **AND** 2 号槽位 `state = EMPTY` 且 `disc` 为空

#### Scenario: 盘匣标识非法

- **WHEN** `magazineId` 不是数字或不大于 0
- **THEN** 返回失败结果与可读提示
- **AND** 不查询数据库

#### Scenario: 盘匣不存在

- **WHEN** 盘匣标识合法但数据库不存在该盘匣
- **THEN** 返回失败结果与可读提示

### Requirement: 3D 转筒页保留快照接口

`GET /api/devices/{deviceId}/snapshot` SHALL 返回与 WebSocket snapshot 一致的平铺结构（转筒、盘匣槽位占用、光驱、机械手），供 3D 转筒页加载；该接口不参与设备页的层级查询契约。

#### Scenario: 3D 转筒页加载

- **WHEN** 3D 转筒页选择设备
- **THEN** 使用 snapshot 接口拿到全部盘匣槽位占用
- **AND** 设备页仍使用 `GET /api/devices/{deviceId}` 的层级详情


设备页 SHALL 只展示设备页签、概览、统计、盘匣导航、光驱与机械手；MUST NOT 展示独立光盘分区或光盘统计卡。光盘信息 SHALL 只在盘匣槽位弹窗中出现。

#### Scenario: 渲染设备页

- **WHEN** 设备详情加载完成
- **THEN** 页面不渲染光盘卡片列表
- **AND** 页面不请求设备光盘列表接口

#### Scenario: 查看槽位内光盘

- **WHEN** 用户双击有盘盘匣
- **THEN** 槽位展示光盘编码与型号
- **AND** 选中槽位内光盘后可创建刻录、扫描或回迁任务

### Requirement: 设备查询标识以字符串传输

设备相关的 `long` 标识 SHALL 以字符串形式出现在 JSON 中，前端 SHALL 在进入页面模型时转换为数值。

#### Scenario: 大标识不丢精度

- **WHEN** 设备标识为 `1793086233962566`
- **THEN** JSON 中该字段为字符串
- **AND** 前端页面模型中的数值与该标识一致
