## ADDED Requirements

### Requirement: 自动填充注解
系统 SHALL 提供 @AutoFill 注解，标记需要自动填充的字段。

#### Scenario: 注解定义
- **WHEN** 实体类字段标注 @AutoFill
- **THEN** 系统识别该字段需要自动填充

#### Scenario: 填充策略
- **WHEN** @AutoFill 指定策略（INSERT/UPDATE/INSERT_UPDATE）
- **THEN** 系统在对应操作时执行填充

### Requirement: 公共字段自动填充
系统 SHALL 自动填充 createTime、updateTime、createUser、updateUser 字段。

#### Scenario: 新增记录填充
- **WHEN** 插入新记录
- **THEN** 系统自动填充 createTime、updateTime、createUser、updateUser

#### Scenario: 更新记录填充
- **WHEN** 更新记录
- **THEN** 系统自动填充 updateTime、updateUser

#### Scenario: 批量操作填充
- **WHEN** 批量插入或更新记录
- **THEN** 系统为每条记录执行自动填充

### Requirement: 用户上下文获取
系统 SHALL 从安全上下文获取当前用户信息。

#### Scenario: 已登录用户
- **WHEN** 当前有已登录用户
- **THEN** 系统使用该用户的用户名填充 createUser/updateUser

#### Scenario: 未登录用户
- **WHEN** 当前无已登录用户（如系统操作）
- **THEN** 系统使用 "system" 填充 createUser/updateUser

### Requirement: 字段类型支持
系统 SHALL 支持多种字段类型的自动填充。

#### Scenario: LocalDateTime 类型
- **WHEN** 字段类型为 LocalDateTime
- **THEN** 系统使用 LocalDateTime.now() 填充

#### Scenario: Long 类型用户ID
- **WHEN** 字段类型为 Long（用户ID）
- **THEN** 系统使用当前用户ID填充

#### Scenario: String 类型用户名
- **WHEN** 字段类型为 String（用户名）
- **THEN** 系统使用当前用户名填充

### Requirement: 填充性能优化
系统 SHALL 优化自动填充性能，避免不必要的性能开销。

#### Scenario: 批量操作优化
- **WHEN** 批量插入/更新大量记录
- **THEN** 系统批量获取用户上下文，避免重复查询

#### Scenario: 缓存用户上下文
- **WHEN** 同一线程中多次填充
- **THEN** 系统缓存用户上下文，避免重复获取
