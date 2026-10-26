## ADDED Requirements

### Requirement: 每种任务拥有独立请求 DTO

系统 SHALL 为每个 `TaskType` 提供独立请求 DTO，不得使用通用 `DeviceActionTaskRequest` 承载所有设备动作。

#### Scenario: 盘匣任务请求
- **WHEN** 创建拉开或关闭盘匣任务
- **THEN** 使用包含 `deviceId`、`magazineId` 的对应请求

#### Scenario: 机械手任务请求
- **WHEN** 创建取盘、放盘、移动或归位任务
- **THEN** 使用包含该动作所需字段的对应请求

#### Scenario: 通用请求移除
- **WHEN** 查看任务请求 DTO
- **THEN** 不存在 `DeviceActionTaskRequest`

### Requirement: 每种任务拥有独立创建端点

系统 SHALL 为每个 `TaskType` 提供独立创建端点，端点只接收该任务的请求 DTO。

#### Scenario: 转筒旋转端点
- **WHEN** 调用 `/api/tasks/drum/rotate`
- **THEN** 只接受包含设备 ID 和目标列的请求

#### Scenario: 光驱清故障端点
- **WHEN** 调用 `/api/tasks/drive/clear-fault`
- **THEN** 只接受包含设备 ID 和光驱 ID 的请求

#### Scenario: 通用端点移除
- **WHEN** 调用 `/api/tasks/device-action`
- **THEN** 接口不存在

### Requirement: 控制器不做 taskType 分支校验

系统 SHALL 让每个创建端点只把对应请求映射为 `CreateTaskCommand`，不得在控制器中按 `taskType` 做 if/switch 资源校验。

#### Scenario: 刻录端点
- **WHEN** 收到刻录请求
- **THEN** 直接映射为 `TaskType.BURN` 命令

#### Scenario: 清故障端点
- **WHEN** 收到清故障请求
- **THEN** 直接映射为对应清故障命令

### Requirement: 统一创建用例保持不变

系统 SHALL 让所有任务端点最终调用 `CreateTaskUseCase.create(CreateTaskCommand)`。

#### Scenario: 端点委托
- **WHEN** 任意任务端点收到合法请求
- **THEN** 调用统一创建用例

#### Scenario: 任务工厂
- **WHEN** 创建任务
- **THEN** `TaskFactory` 仍按 `TaskType` 选择 spec

### Requirement: 前端按任务类型调用 API

系统 SHALL 让前端为每个任务类型提供独立 API 方法并使用对应请求类型。

#### Scenario: 转筒旋转
- **WHEN** 操作员点击转筒旋转
- **THEN** 前端调用转筒旋转任务 API

#### Scenario: 打开盘匣
- **WHEN** 操作员点击打开盘匣
- **THEN** 前端调用打开盘匣任务 API

### Requirement: 外部契约变更

系统 SHALL 删除通用设备动作请求和端点，这是 **BREAKING** 变更。

#### Scenario: 旧客户端
- **WHEN** 旧客户端调用 `/api/tasks/device-action`
- **THEN** 请求失败

#### Scenario: 新客户端
- **WHEN** 客户端调用具体任务端点
- **THEN** 返回统一 `TaskResult`
