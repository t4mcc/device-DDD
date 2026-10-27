## ADDED Requirements

### Requirement: UI 先取列表再取详情

系统 SHALL 让设备页首屏和手动刷新先调用 `GET /api/devices` 获取摘要列表，再按当前 `deviceId` 调用 `GET /api/devices/{deviceId}` 获取详情。

#### Scenario: 首屏加载

- **WHEN** 页面初始化
- **THEN** 先收到设备摘要列表，再请求当前设备详情并渲染

#### Scenario: 刷新

- **WHEN** 点击刷新
- **THEN** 重新加载摘要列表，并请求当前设备详情

### Requirement: 设备以 Tab 展示

系统 SHALL 把设备摘要列表渲染为 Tab 页签，Tab 标签使用设备名称；默认激活第一个 Tab，点击其他 Tab 时只请求该设备 ID 的详情。

#### Scenario: 首次加载

- **WHEN** 设备列表返回
- **THEN** 为每台设备渲染一个 Tab，默认激活第一个并请求其详情

#### Scenario: 点击其他 Tab

- **WHEN** 用户点击另一个设备 Tab
- **THEN** 激活该 Tab，请求 `/api/devices/{id}` 并重连该设备实时通道，不请求其他设备详情

#### Scenario: 刷新后保留激活 Tab

- **WHEN** 刷新设备列表且当前激活设备仍存在
- **THEN** 保持当前 Tab 激活，只刷新其详情

#### Scenario: 激活设备被删除

- **WHEN** 删除当前设备后刷新列表
- **THEN** 关闭该 Tab，并激活相邻剩余 Tab；没有剩余设备时显示空状态

#### Scenario: 列表为空

- **WHEN** 设备列表为空
- **THEN** 不渲染 Tab，显示“暂无设备”，不请求详情

### Requirement: 切换设备只请求该设备详情

系统 SHALL 在设备切换时只请求新设备详情，不重新请求所有设备详情。

#### Scenario: 切换设备

- **WHEN** 用户选择另一台设备
- **THEN** UI 请求 `GET /api/devices/{newId}` 并重连实时通道

### Requirement: 增删设备后的加载

系统 SHALL 在添加设备成功后刷新摘要列表并请求新设备详情；删除成功后刷新列表并请求剩余设备详情，没有设备时清空。

#### Scenario: 添加设备

- **WHEN** 添加成功
- **THEN** 列表包含新设备，页面请求并显示新设备详情

#### Scenario: 删除设备

- **WHEN** 删除成功
- **THEN** 列表刷新，自动切到剩余设备详情或清空场景

### Requirement: 列表请求失败可重试

系统 SHALL 在摘要列表请求失败时展示错误，不阻止后续刷新；详情请求失败时保留设备选择并展示原因。

#### Scenario: 列表失败

- **WHEN** `GET /api/devices` 失败
- **THEN** 显示错误，用户可再次刷新

#### Scenario: 详情失败

- **WHEN** 详情请求失败
- **THEN** 保留当前设备 ID，显示错误
