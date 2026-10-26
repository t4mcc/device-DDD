## ADDED Requirements

### Requirement: 创建任务命令只含资源 ID

系统 SHALL 让 `CreateTaskCommand` 只包含 `discId`、`magazineId`、`driveId`、`deviceId` 等资源 ID，不得保留 `sourceLocation` 或源位置坐标字段。

#### Scenario: 取盘命令

- **WHEN** 创建取盘任务
- **THEN** 命令包含 `deviceId` 与 `discId`

#### Scenario: 移盘命令

- **WHEN** 创建移盘任务
- **THEN** 命令包含 `discId` 与目标 `driveId`

### Requirement: 解析器只校验资源 ID

系统 SHALL 让 `TaskResourceResolver` 只校验显式 ID 是否存在，并允许放盘从机械手当前携带状态补全 `discId`；不得再按 `column/layer/slot/discIndex` 解析资源。

#### Scenario: 显式光盘 ID

- **WHEN** 命令携带 `discId`
- **THEN** 解析器只校验光盘存在

#### Scenario: 无光盘 ID

- **WHEN** 取盘/移盘/刻录命令缺少 `discId`
- **THEN** 返回明确失败，不尝试按位置解析

#### Scenario: 放盘携带盘片

- **WHEN** 放盘命令缺少 `discId` 且机械手携带光盘
- **THEN** 解析器使用携带盘片补全

### Requirement: 公开任务接口保持 ID-only

系统 SHALL 保持 `/api/tasks/**` 只接受资源 ID，不因本次 UI 改造重新引入位置字段。

#### Scenario: 请求结构

- **WHEN** 外部调用方创建任务
- **THEN** 请求字段保持 ID-only

#### Scenario: UI 与外部共用

- **WHEN** UI 与外部调用方创建同类任务
- **THEN** 使用相同的请求结构和任务创建流程

### Requirement: 物理坐标由后端从数据库解析

系统 SHALL 在资源寻址类任务（开合盘匣、取盘、移盘、刻录、扫描、回迁、放盘）中只通过 ID 定位资源；后端 SHALL 按 ID 从数据库加载实体，读取实体中的 `column/layer/slot` 后驱动 PLC，不得要求请求携带坐标。

#### Scenario: 任务执行

- **WHEN** 后端收到按 ID 的资源寻址任务
- **THEN** 从数据库加载光盘/盘匣/光驱实体，并用实体坐标调用设备执行端口

#### Scenario: 直接机构命令例外

- **WHEN** 请求是转筒旋转或机械手移动
- **THEN** 可以直接携带 `column/layer/slot`，因为这些命令的目标就是机构位置
