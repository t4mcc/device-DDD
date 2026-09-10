## 1. 依赖配置

- [x] 1.1 在 device-job-infrastructure/pom.xml 中添加 mybatis-plus-boot-starter 依赖
- [x] 1.2 在 device-job-infrastructure/pom.xml 中添加 dynamic-datasource-spring-boot-starter 依赖
- [x] 1.3 在 device-job-app/pom.xml 中添加配置依赖

## 2. MyBatis-Plus 全局配置

- [x] 2.1 创建 MybatisPlusConfig 配置类
- [x] 2.2 配置分页插件 PaginationInnerInterceptor
- [x] 2.3 配置乐观锁插件 OptimisticLockerInnerInterceptor
- [x] 2.4 配置逻辑删除插件（如需要）
- [x] 2.5 配置 ID 生成策略（雪花算法）

## 3. 公共字段自动填充

- [x] 3.1 创建 @AutoFill 注解
- [x] 3.2 创建 AutoFillHandler 实现 MetaObjectHandler
- [x] 3.3 实现 createTime/updateTime 自动填充
- [x] 3.4 实现 createUser/updateUser 自动填充
- [x] 3.5 创建 UserContext 获取当前用户信息

## 4. 多数据源配置

- [x] 4.1 配置 application.yml 数据源属性
- [x] 4.2 配置 application-dev.yml 开发环境数据源
- [x] 4.3 配置 application-test.yml 测试环境数据源
- [x] 4.4 配置 application-prod.yml 生产环境数据源
- [x] 4.5 测试 @DS 注解动态切换

## 5. SQL 方言抽象层

- [x] 5.1 创建 DialectStrategy 接口
- [x] 5.2 实现 MySQLDialect 类
- [x] 5.3 实现 PostgreSQLDialect 类
- [x] 5.4 实现 H2Dialect 类
- [x] 5.5 创建 DialectFactory 工厂类

## 6. BaseMapper 扩展

- [x] 6.1 创建 BasePlusMapper<T> 接口
- [x] 6.2 实现批量插入优化方法
- [x] 6.3 实现分页查询封装方法
- [x] 6.4 实现条件构造器增强方法

## 7. 测试验证

- [ ] 7.1 编写 MybatisPlusConfig 单元测试
- [ ] 7.2 编写 AutoFillHandler 单元测试
- [ ] 7.3 编写 DialectFactory 单元测试
- [ ] 7.4 编写多数据源切换集成测试
- [ ] 7.5 验证 H2 测试环境下所有功能正常

## 8. 文档更新

- [ ] 8.1 更新 infrastructure 模块 README
- [ ] 8.2 更新配置说明文档
- [ ] 8.3 更新开发指南（如有）
