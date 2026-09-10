## Context

当前项目采用 DDD + 六边形架构，基础设施层位于 `device-job-infrastructure` 模块。需要完善 MyBatis-Plus 集成，建立统一的持久化基础设施，隔离不同数据库的方言差异。

现有代码结构：
- `device-job-infrastructure`: 适配器层，包含 Mapper、Repository 实现
- `device-job-app`: Spring Boot 启动模块，包含配置
- 已有 Flyway 迁移脚本

约束条件：
- Java 17 / Spring Boot 3.5
- MyBatis-Plus（非原生 MyBatis）
- 需要支持多环境（dev/test/prod）
- 保持 DDD 架构的整洁性

## Goals / Non-Goals

**Goals:**
- 建立 MyBatis-Plus 全局配置（分页、乐观锁、自动填充）
- 实现多数据源配置与动态切换
- 创建 SQL 方言抽象层，隔离 MySQL/PostgreSQL/H2 差异
- 统一公共字段自动填充（审计字段）
- 扩展 BaseMapper 提供通用 CRUD 增强

**Non-Goals:**
- 不涉及具体业务 Mapper 的实现（各聚合自行实现）
- 不实现读写分离（仅支持多数据源切换）
- 不处理数据迁移（已有 Flyway）

## Decisions

### 1. MyBatis-Plus 配置方式

**决策**: 使用 `MybatisPlusConfig` 配置类 + `application.yml` 配置

**理由**:
- Spring Boot 自动配置 + 手动配置类更灵活
- 可以按环境覆盖配置
- 便于测试时替换

**备选方案**:
- 纯 YAML 配置：不够灵活，无法动态调整
- 注解配置：散落在各处，不易维护

### 2. 多数据源方案

**决策**: 使用 `dynamic-datasource-spring-boot-starter`（苞米豆官方）

**理由**:
- 与 MyBatis-Plus 深度集成
- 支持 `@DS` 注解动态切换
- 支持主从分离、多环境
- 社区活跃，文档完善

**备选方案**:
- Spring AbstractRoutingDataSource：需要手动实现太多
- ShardingSphere-Proxy：过于重量级
- 自研路由：维护成本高

### 3. 方言抽象策略

**决策**: 通用操作走 MyBatis-Plus，方言差异部分单独实现

**分层策略**:
```
通用层 (MyBatis-Plus 统一处理)
  ├── CRUD 操作
  ├── 分页查询
  ├── 条件构造器
  ├── 逻辑删除
  └── 乐观锁

方言层 (PG/MySQL 各自实现)
  ├── 特有 SQL 语法
  ├── 特有函数
  ├── 数据类型映射
  └── 批量操作语法
```

**案例: 分页查询差异**

| 场景 | MySQL | PostgreSQL |
|------|-------|------------|
| 基础分页 | `LIMIT 10 OFFSET 20` | `LIMIT 10 OFFSET 20` (相同) |
| 带排序分页 | `ORDER BY id LIMIT 10 OFFSET 20` | `ORDER BY id LIMIT 10 OFFSET 20` (相同) |
| 子查询分页 | `SELECT * FROM (子查询) t LIMIT 10` | `SELECT * FROM (子查询) t LIMIT 10` (相同) |

> **结论**: 分页语法 PG 和 MySQL 基本一致，MyBatis-Plus 的 `PaginationInnerInterceptor` 已处理。

**案例: 特有函数差异**

| 功能 | MySQL | PostgreSQL |
|------|-------|------------|
| 字符串拼接 | `CONCAT(a, b)` | `a \|\| b` |
| 日期格式化 | `DATE_FORMAT(date, '%Y-%m')` | `TO_CHAR(date, 'YYYY-MM')` |
| JSON 查询 | `JSON_EXTRACT(json, '$.key')` | `json->>'key'` |
| 正则匹配 | `REGEXP` | `~` |
| 递归查询 | `WITH RECURSIVE` (8.0+) | `WITH RECURSIVE` (原生支持) |

**案例: 批量操作差异**

```sql
-- MySQL: INSERT ... ON DUPLICATE KEY UPDATE
INSERT INTO task (id, name, status) VALUES
  (1, 'task1', 'RUNNING'),
  (2, 'task2', 'FAILED')
ON DUPLICATE KEY UPDATE status = VALUES(status);

-- PostgreSQL: INSERT ... ON CONFLICT DO UPDATE
INSERT INTO task (id, name, status) VALUES
  (1, 'task1', 'RUNNING'),
  (2, 'task2', 'FAILED')
ON CONFLICT (id) DO UPDATE SET status = EXCLUDED.status;
```

**实现方式**:
```
DialectStrategy (接口)
  ├── batchUpsert()        // 批量 upsert
  ├── concat()             // 字符串拼接
  ├── dateFormat()         // 日期格式化
  └── jsonExtract()        // JSON 查询

MySQLDialect implements DialectStrategy
PostgreSQLDialect implements DialectStrategy
```

**理由**:
- 通用操作不重复造轮子，直接用 MyBatis-Plus
- 方言差异封装在策略类中，业务代码无感知
- 新增方言只需新增实现类，符合开闭原则

**备选方案**:
- 纯策略模式（当前方案）：清晰，但每个方言都要实现全部方法
- 模板方法模式：基类提供默认实现，子类覆盖差异部分 ← **推荐，减少重复代码**

### 4. 公共字段填充

**决策**: 使用 MyBatis-Plus `MetaObjectHandler` + 自定义注解

**实现**:
- `@AutoFill` 注解标记需要自动填充的字段
- `AutoFillHandler` 实现 `MetaObjectHandler`
- 支持 `createTime`、`updateTime`、`createUser`、`updateUser`

**理由**:
- 声明式，减少样板代码
- 与 MyBatis-Plus 原生集成
- 可扩展（如 tenantId）

### 5. BaseMapper 扩展

**决策**: 创建 `BasePlusMapper<T>` 扩展基础 Mapper

**功能**:
- 批量插入（优化版）
- 逻辑删除增强
- 分页查询封装
- 条件构造器增强

**理由**:
- 统一通用功能，减少重复代码
- 便于统一优化（如批量插入性能）
- 与现有 Repository 模式兼容

## Risks / Trade-offs

### 风险 1: 多数据源事务一致性
- **风险**: 跨数据源操作无法保证事务一致性
- **缓解**: 业务层面避免跨数据源事务，使用最终一致性

### 风险 2: 方言兼容性
- **风险**: 某些 SQL 在特定方言下无法运行
- **缓解**: 单元测试覆盖所有方言，CI 中使用 H2 测试

### 风险 3: 性能开销
- **风险**: 动态数据源切换有性能开销
- **缓解**: 使用 ThreadLocal 缓存，避免频繁切换

### 权衡
- **灵活性 vs 复杂性**: 多数据源增加了配置复杂度，但提供了环境隔离能力
- **抽象 vs 性能**: 方言抽象层有少量性能开销，但换来可维护性
