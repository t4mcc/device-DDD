## ADDED Requirements

### Requirement: 控件永不禁用

系统 SHALL 让滚筒模拟器页面的所有按钮和输入控件在任何设备状态下都保持可点击，不得通过 `disabled` 属性或等价逻辑阻止用户操作。

#### Scenario: 设备未注册

- **WHEN** 页面尚未注册设备
- **THEN** 注册、激活和所有控制按钮仍可点击，点击后由后端返回失败原因

#### Scenario: 任务执行中

- **WHEN** 设备已有 `RUNNING` 任务
- **THEN** 所有按钮仍可点击，新命令发送到后端并进入排队

### Requirement: UI 不包含任务规则

系统 SHALL NOT 在前端实现资源存在性、设备状态、动作顺序、光盘位置或刻录进度等任务判断；前端只负责发送用户意图。

#### Scenario: 点击取盘但盘位为空

- **WHEN** 用户点击“抓取到机械手”
- **THEN** 前端仍发送取盘命令，由后端返回失败原因并展示

#### Scenario: 代码中不存在 can 判断

- **WHEN** 检查 `useDrumAnimation.ts`
- **THEN** 不存在 `canRotate/canMoveArm/canPick/canDeliver/canMoveDisc/canBurn/canReturn` 等规则函数

### Requirement: 点击即发送命令

系统 SHALL 在每次点击时立即向后端发送对应命令，不得因为 `loading`、动画或本地状态而静默丢弃点击。

#### Scenario: 连续点击

- **WHEN** 用户快速连续点击同一按钮两次
- **THEN** 前端发送两次请求，后端按设备排队并逐条执行或拒绝

### Requirement: 页面状态只来自后端

系统 SHALL 使用后端快照和 WebSocket 事件驱动设备状态展示；不得在本地模拟任务结果或刻录进度。

#### Scenario: 收到快照

- **WHEN** WebSocket 收到 `snapshot`
- **THEN** 转筒、机械手、盘匣、光驱和刻录状态按快照渲染

#### Scenario: 刻录状态

- **WHEN** 后端推送 `BURN_STARTED`、`BURN_COMPLETED` 或 `BURN_FAILED`
- **THEN** 页面更新刻录显示，不启动本地计时器

### Requirement: 仅保留视图选择状态

系统 SHALL 仅在前端保留用户当前查看的列/层/盘匣/盘位/光驱选择，选择操作不得触发任务或业务校验。

#### Scenario: 切换选中光驱

- **WHEN** 用户点击 `Drive 2`
- **THEN** 只更新高亮，不发送任务请求

### Requirement: 后端错误可见

系统 SHALL 将后端返回的失败原因展示给用户，并保持控件可继续点击。

#### Scenario: 命令被拒绝

- **WHEN** 后端返回失败或错误事件
- **THEN** 页面显示错误信息，按钮仍可用于下一次尝试
