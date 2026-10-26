## ADDED Requirements

### Requirement: 设备列表与切换

系统 SHALL 在滚筒模拟器页面提供设备列表/选择；设备数据只来自 `GET /api/devices`，切换设备时重新连接该设备的实时通道，3D 场景按列表项中的转筒/光驱/机械手结构重建。

#### Scenario: 切换设备

- **WHEN** 用户选择另一台设备
- **THEN** UI 断开旧设备订阅、连接新设备并用列表项数据渲染

#### Scenario: 新设备布局不同

- **WHEN** 新设备型号的列/层/盘匣/光驱数量不同
- **THEN** 3D 场景与控件数量按列表项中的结构重建

#### Scenario: 目标结构

- **WHEN** 加载目标型号设备
- **THEN** 页面按 6 列 × 12 层 × 5 盘匣/层 × 12 盘/盘匣渲染

### Requirement: 单一读取接口

系统 SHALL 让设备页只调用 `GET /api/devices` 获取设备结构；不得再调用 `/api/devices/query/status|drum|drives|robots|magazines|discs`。

#### Scenario: 首屏加载

- **WHEN** 打开设备页
- **THEN** 只请求设备列表，并从中取当前设备的光驱/机械手/转筒/盘匣

#### Scenario: 手动刷新

- **WHEN** 点击刷新
- **THEN** 重新请求设备列表，不调用分散查询接口

### Requirement: 添加设备按钮

系统 SHALL 提供“添加设备”按钮，使用设备 ID/IP/端口表单调用 `POST /api/devices`；成功后刷新设备列表并切换到新设备，失败时展示后端原因。

#### Scenario: 添加成功

- **WHEN** 点击添加且后端建档成功
- **THEN** 新设备出现在列表并被选中，页面显示其快照

#### Scenario: 添加失败

- **WHEN** 设备 ID 已存在或 PLC 读取型号失败
- **THEN** 页面显示错误，当前设备与场景保持不变

#### Scenario: 任意点击

- **WHEN** 未注册设备或表单为空
- **THEN** 添加按钮仍可点击，由后端返回校验错误

### Requirement: 删除设备按钮

系统 SHALL 提供“删除设备”按钮，对当前选中设备调用 `DELETE /api/devices/{deviceId}`；成功后清空场景、断开实时通道并刷新列表，失败时保留当前状态并展示原因。

#### Scenario: 删除成功

- **WHEN** 当前设备空闲且删除成功
- **THEN** 页面回到未注册状态，设备从列表移除

#### Scenario: 删除被拒绝

- **WHEN** 设备有运行中/待执行任务或持锁
- **THEN** 页面显示后端原因，设备与场景不变

#### Scenario: 无禁用

- **WHEN** 检查页面
- **THEN** 添加/删除按钮没有 `disabled`，前端不做任务状态拦截

### Requirement: 资源 ID 查表随设备切换

系统 SHALL 在切换设备后重建盘匣/光盘/光驱 ID 查表，任务请求不得使用上一台设备的 ID。

#### Scenario: 切换后取盘

- **WHEN** 切换设备后点击取盘
- **THEN** 使用新快照中的 `discId` 提交请求
