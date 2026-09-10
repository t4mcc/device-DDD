## Why

当前项目的基础设施层需要完善 MyBatis-Plus 集成，包括数据源配置、多方言支持（MySQL/PostgreSQL/H2等）、自动填充、分页插件等。这些是 DDD 架构中持久化层的核心基础设施，需要统一规范并隔离方言差异。

## What Changes

- 新增 MyBatis-Plus 全局配置（分页插件、乐观锁、自动填充）— **通用层，PG/MySQL 共用**
- 新增多数据源配置（支持开发/测试/生产环境切换）
- 新增方言抽象层 — **PG 和 MySQL 差异部分单独实现**
  - MySQL: `ON DUPLICATE KEY UPDATE`、`CONCAT()`、`DATE_FORMAT()`
  - PostgreSQL: `ON CONFLICT DO UPDATE`、`||`、`TO_CHAR()`
- 新增公共字段自动填充（createTime、updateTime、createUser、updateUser）— **通用层**
- 新增 BaseMapper 扩展（通用 CRUD 增强）— **通用层**
- 新增数据源路由注解（@DS）支持动态数据源切换

## Capabilities

### New Capabilities

- `mybatis-plus-config`: MyBatis-Plus 全局配置，包括分页插件、乐观锁插件、自动填充处理器
- `multi-datasource`: 多数据源配置与动态切换，支持主从分离和多环境数据源
- `dialect-abstraction`: SQL 方言抽象层，隔离不同数据库的方言差异（如分页语法、函数差异）
- `common-fields`: 公共字段自动填充，统一处理审计字段（createTime、updateTime 等）

### Modified Capabilities

（无现有能力需要修改）

## Impact

- 影响模块：`device-job-infrastructure`、`device-job-app`
- 新增依赖：`mybatis-plus-boot-starter`、`dynamic-datasource-spring-boot-starter`
- 配置文件：`application.yml`、`application-dev.yml`、`application-prod.yml`
- 数据库迁移脚本：Flyway 迁移文件可能需要调整
