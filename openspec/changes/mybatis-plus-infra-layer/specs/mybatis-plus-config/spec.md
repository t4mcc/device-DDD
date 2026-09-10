## ADDED Requirements

### Requirement: MyBatis-Plus 分页插件配置
系统 SHALL 配置 MyBatis-Plus 分页插件，支持物理分页。

#### Scenario: 分页查询执行
- **WHEN** 调用 Mapper 的分页查询方法
- **THEN** 系统自动添加 LIMIT/OFFSET 子句，返回分页结果

#### Scenario: 分页参数验证
- **WHEN** 分页参数无效（page < 1 或 size < 1）
- **THEN** 系统抛出 IllegalArgumentException

### Requirement: 乐观锁插件配置
系统 SHALL 配置乐观锁插件，支持基于 version 字段的并发控制。

#### Scenario: 乐观锁更新
- **WHEN** 更新实体时携带 version 字段
- **THEN** 系统自动添加 WHERE version = ? 条件

#### Scenario: 版本冲突检测
- **WHEN** 更新时 version 不匹配
- **THEN** 系统返回受影响行数为 0，不抛出异常

### Requirement: 自动填充处理器
系统 SHALL 配置 MetaObjectHandler，支持公共字段自动填充。

#### Scenario: 新增记录自动填充
- **WHEN** 插入新记录且字段标注 @AutoFill
- **THEN** 系统自动填充 createTime、updateTime、createUser、updateUser

#### Scenario: 更新记录自动填充
- **WHEN** 更新记录且字段标注 @AutoFill
- **THEN** 系统自动填充 updateTime、updateUser

### Requirement: 逻辑删除配置
系统 SHALL 配置逻辑删除，支持软删除。

#### Scenario: 逻辑删除查询
- **WHEN** 查询已逻辑删除的记录
- **THEN** 系统自动过滤已删除记录

#### Scenario: 逻辑删除恢复
- **WHEN** 调用乐观锁恢复方法
- **THEN** 系统将 deleted 字段设为 false

### Requirement: ID 生成策略
系统 SHALL 配置 ID 生成策略，支持雪花算法。

#### Scenario: 新增记录生成 ID
- **WHEN** 插入新记录且未指定 ID
- **THEN** 系统自动生成雪花算法 ID
