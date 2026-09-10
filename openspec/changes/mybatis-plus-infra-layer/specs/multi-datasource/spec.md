## ADDED Requirements

### Requirement: 多数据源配置
系统 SHALL 支持配置多个数据源，包括主数据源和可选的从数据源。

#### Scenario: 默认数据源配置
- **WHEN** 应用启动且未指定数据源
- **THEN** 系统使用主数据源（master）

#### Scenario: 环境数据源配置
- **WHEN** 应用在 dev/test/prod 环境启动
- **THEN** 系统使用对应环境的数据源配置

### Requirement: 动态数据源切换
系统 SHALL 支持通过 @DS 注解动态切换数据源。

#### Scenario: 方法级数据源切换
- **WHEN** Service 方法标注 @DS("slave")
- **THEN** 该方法内所有数据库操作使用 slave 数据源

#### Scenario: 类级数据源切换
- **WHEN** 类标注 @DS("slave")
- **THEN** 该类内所有方法使用 slave 数据源

#### Scenario: 数据源不存在
- **WHEN** 指定的数据源名称不存在
- **THEN** 系统抛出 DataSourceNotFoundException

### Requirement: 数据源健康检查
系统 SHALL 提供数据源健康检查端点。

#### Scenario: 数据源连通性检查
- **WHEN** 调用健康检查端点
- **THEN** 系统返回所有数据源的连接状态

#### Scenario: 数据源故障检测
- **WHEN** 某数据源连接失败
- **THEN** 系统标记该数据源为 DOWN 状态

### Requirement: 数据源配置热更新
系统 SHALL 支持数据源配置的热更新（可选）。

#### Scenario: 配置文件更新
- **WHEN** 数据源配置文件更新
- **THEN** 系统重新加载数据源配置（需重启或支持热更新）

### Requirement: 数据源隔离
系统 SHALL 确保不同数据源之间的操作隔离。

#### Scenario: 线程级数据源隔离
- **WHEN** 同一线程中切换数据源
- **THEN** 使用 ThreadLocal 确保数据源隔离
