## ADDED Requirements

### Requirement: UI 专用命令接口

系统 SHALL 提供 `/api/ui/tasks/**` 接口，供内置 UI 提交位置意图；该接口不得作为对外合作方契约，也不得改变 `/api/tasks/**` 的 ID-only 结构。

#### Scenario: UI 提交取盘

- **WHEN** UI 调用 `/api/ui/tasks/disc/pick` 并提交 `column/layer/slot/discIndex`
- **THEN** 后端解析出 `discId` 后创建任务

#### Scenario: UI 提交开合盘匣

- **WHEN** UI 调用 `/api/ui/tasks/magazine/open` 并提交 `column/layer/slot`
- **THEN** 后端解析出 `magazineId` 后创建任务

### Requirement: 后端解析 UI 位置

系统 SHALL 由后端把 UI 的物理位置解析为资源 ID，UI 不得自行计算 `discId`/`magazineId`。

#### Scenario: 取盘位置解析

- **WHEN** UI 提交源位置
- **THEN** 后端通过 `DiscRepository.findByPosition` 解析 `discId`

#### Scenario: 盘匣位置解析

- **WHEN** UI 提交 `column/layer/slot`
- **THEN** 后端通过 `MagazineRepository.findByCoordinate` 解析 `magazineId`

### Requirement: UI 接口复用任务创建流程

系统 SHALL 让 UI 接口在解析后走与公开 API 相同的创建用例、校验和按设备串行调度，不产生第二套任务生命周期。

#### Scenario: 设备忙碌

- **WHEN** UI 提交命令时设备已有运行中任务
- **THEN** 新任务进入 `PENDING` 并由同一调度器排队执行

#### Scenario: 非法位置

- **WHEN** UI 提交的列/层/盘匣/盘位不存在
- **THEN** 返回失败和明确错误原因，不创建任务

### Requirement: UI 放盘按意图解析

系统 SHALL 让 UI 通过 `targetType` 表达交盘或还盘：`DRIVE` 使用 `driveId`，`SLOT` 使用机械手携带盘片的原位，UI 不要求提供 `discId`。

#### Scenario: 向后交盘

- **WHEN** UI 提交 `targetType=DRIVE` 与 `driveId`
- **THEN** 后端使用机械手当前携带盘片创建交盘任务

#### Scenario: 归还盘匣

- **WHEN** UI 提交 `targetType=SLOT`
- **THEN** 后端按携带盘片的 `homeLocation` 创建还盘任务
