## ADDED Requirements

### Requirement: SQL 方言抽象接口
系统 SHALL 定义 DialectStrategy 接口，抽象不同数据库的 SQL 差异。

#### Scenario: 接口定义
- **WHEN** 系统启动
- **THEN** DialectStrategy 接口包含分页、函数、类型映射等方法

### Requirement: 通用操作走 MyBatis-Plus
系统 SHALL 将通用数据库操作委托给 MyBatis-Plus 处理，不重复实现。

#### Scenario: CRUD 操作
- **WHEN** 执行增删改查操作
- **THEN** 系统使用 MyBatis-Plus 的 BaseMapper 方法

#### Scenario: 条件构造器
- **WHEN** 构建查询条件
- **THEN** 系统使用 MyBatis-Plus 的 QueryWrapper/LambdaQueryWrapper

#### Scenario: 分页查询
- **WHEN** 执行分页查询
- **THEN** 系统使用 MyBatis-Plus 的 PaginationInnerInterceptor

### Requirement: MySQL 方言实现
系统 SHALL 实现 MySQLDialect，支持 MySQL 特定语法。

#### Scenario: MySQL 批量 upsert
- **WHEN** 需要批量插入或更新记录
- **THEN** 系统生成 INSERT ... ON DUPLICATE KEY UPDATE 语法

#### Scenario: MySQL 字符串拼接
- **WHEN** 调用字符串拼接函数
- **THEN** 系统生成 CONCAT(a, b) 语法

#### Scenario: MySQL 日期格式化
- **WHEN** 调用日期格式化函数
- **THEN** 系统生成 DATE_FORMAT(date, format) 语法

#### Scenario: MySQL JSON 查询
- **WHEN** 查询 JSON 字段
- **THEN** 系统生成 JSON_EXTRACT(json, '$.key') 语法

### Requirement: PostgreSQL 方言实现
系统 SHALL 实现 PostgreSQLDialect，支持 PostgreSQL 特定语法。

#### Scenario: PostgreSQL 批量 upsert
- **WHEN** 需要批量插入或更新记录
- **THEN** 系统生成 INSERT ... ON CONFLICT DO UPDATE 语法

#### Scenario: PostgreSQL 字符串拼接
- **WHEN** 调用字符串拼接函数
- **THEN** 系统生成 a || b 语法

#### Scenario: PostgreSQL 日期格式化
- **WHEN** 调用日期格式化函数
- **THEN** 系统生成 TO_CHAR(date, format) 语法

#### Scenario: PostgreSQL JSON 查询
- **WHEN** 查询 JSON 字段
- **THEN** 系统生成 json->>'key' 语法

### Requirement: H2 方言实现
系统 SHALL 实现 H2Dialect，支持 H2 内存数据库语法。

#### Scenario: H2 分页语法
- **WHEN** 使用 H2 数据源执行分页查询
- **THEN** 系统生成 LIMIT count OFFSET offset 语法

#### Scenario: H2 兼容性
- **WHEN** 测试环境使用 H2
- **THEN** 所有 MySQL/PostgreSQL 特有语法被正确转换

### Requirement: 方言工厂
系统 SHALL 实现 DialectFactory，根据数据源类型自动选择方言。

#### Scenario: 自动方言选择
- **WHEN** 系统启动并检测数据源类型
- **THEN** DialectFactory 自动选择对应的方言实现

#### Scenario: 方言注册
- **WHEN** 新增数据库类型支持
- **THEN** 通过 DialectFactory 注册新的方言实现

### Requirement: 方言扩展性
系统 SHALL 支持新增方言实现，无需修改现有代码。

#### Scenario: 新增方言
- **WHEN** 需要支持新的数据库类型
- **THEN** 只需实现 DialectStrategy 接口并注册

### Requirement: 方言差异案例文档
系统 SHALL 提供 PG vs MySQL 差异的案例文档。

#### Scenario: 案例文档内容
- **WHEN** 开发者查看方言文档
- **THEN** 能看到具体的 SQL 差异对比和使用示例
