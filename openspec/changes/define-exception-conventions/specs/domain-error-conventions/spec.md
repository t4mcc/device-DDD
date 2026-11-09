# Spec Delta

## Purpose

定义领域层异常分类与使用边界，让调用方能够区分参数错误和业务规则违反，同时避免机械地把所有领域异常统一替换成业务异常。

## ADDED Requirements

### Requirement: 参数错误使用 IllegalArgumentException

系统 SHALL 在所有层对调用参数做校验时抛出 `IllegalArgumentException`，包括空值、空白字符串、非法 ID、非正数、格式错误、缺少必填字段和非法枚举值。

#### Scenario: 缺少必填参数
- **WHEN** 创建聚合或值对象时必填 ID 为空
- **THEN** 系统抛出 `IllegalArgumentException`

#### Scenario: 参数范围非法
- **WHEN** 文件大小、容量或列号等参数不在允许范围内
- **THEN** 系统抛出 `IllegalArgumentException`

#### Scenario: 非法枚举值
- **WHEN** 请求携带无法解析的模式或型号字符串
- **THEN** 系统抛出 `IllegalArgumentException`

### Requirement: 业务规则违反使用 DomainException

系统 SHALL 在领域规则不允许某个操作时抛出 `DomainException`，包括状态迁移非法、资源冲突、容量不足、配置已冻结和跨聚合业务约束不满足。

#### Scenario: 状态迁移非法
- **WHEN** 对不处于允许状态的聚合执行状态迁移
- **THEN** 系统抛出 `DomainException`

#### Scenario: 容量不足
- **WHEN** 追加文件会超过逻辑盘剩余容量
- **THEN** 系统抛出 `DomainException`

#### Scenario: 配置已冻结
- **WHEN** 策略已经产生逻辑盘后再次修改策略配置
- **THEN** 系统抛出 `DomainException`

#### Scenario: 跨聚合业务约束不满足
- **WHEN** 策略和盘匣不属于同一设备却尝试绑定
- **THEN** 系统抛出 `DomainException`

### Requirement: DomainException 是不可受检异常

`DomainException` MUST 位于领域模块，继承 `RuntimeException`，并提供带消息和带原因构造器。

#### Scenario: 业务异常传播
- **WHEN** 领域方法抛出 `DomainException`
- **THEN** 调用方无需声明受检异常即可传播，并能读取错误消息和原始原因

### Requirement: IllegalStateException 仅表达技术或编程错误

`IllegalStateException` MUST NOT 用于表达领域业务规则；领域对象的状态或业务约束违反 MUST 使用 `DomainException`。

#### Scenario: 业务状态检查
- **WHEN** 聚合因为业务状态不允许而拒绝操作
- **THEN** 抛出 `DomainException` 而不是 `IllegalStateException`

#### Scenario: 编程错误
- **WHEN** 代码遇到不可能出现的内部编程错误
- **THEN** 可以使用 `IllegalStateException`

### Requirement: 保留具体业务异常

已有或新增的具体业务异常 SHALL 继承 `DomainException`，保留自身语义，而不是统一退化为基类异常。

#### Scenario: 光盘序列号冲突
- **WHEN** 光盘序列号已绑定到其他光盘
- **THEN** 系统抛出 `DiscSerialNumberConflictException`，且该异常属于 `DomainException`

### Requirement: 禁止机械替换领域异常

异常调整 MUST 逐处判断语义；不得把领域层所有异常统一替换成 `DomainException`，不得把参数校验改成业务异常。

#### Scenario: 审计参数校验
- **WHEN** 审计发现某处只是检查 ID 或数值是否为空/合法
- **THEN** 保留 `IllegalArgumentException`

#### Scenario: 审计业务规则
- **WHEN** 审计发现某处检查状态、容量、冲突或冻结规则
- **THEN** 改为 `DomainException`

### Requirement: 接口层保持返回结构兼容

异常类型调整 MUST NOT 改变现有 HTTP 接口路径和响应结构；接口层可以继续统一捕获异常并返回既有响应模型。

#### Scenario: 业务异常返回
- **WHEN** 接口调用触发 `DomainException`
- **THEN** 返回结构与调整前一致，错误消息来自异常

### Requirement: 项目规则文档化

`AGENTS.md` SHALL 记录异常分类规则、`DomainException` 的使用边界和禁止机械替换的约束。

#### Scenario: 新代码遵循规则
- **WHEN** 开发者新增领域校验
- **THEN** 可以根据 `AGENTS.md` 判断使用 `IllegalArgumentException` 还是 `DomainException`
