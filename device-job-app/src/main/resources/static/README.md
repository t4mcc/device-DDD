# 设备任务管理系统 - 测试页面使用说明

## 🚀 快速开始

1. **启动应用程序**
   - 确保Redis服务器正在运行 (默认: localhost:6379)
   - 启动Spring Boot应用程序
   - 访问: http://localhost:8081

2. **测试流程建议**

### 第一步：注册资源
```
资源ID: 1
资源类型: DRIVE (光驱)
点击 "注册资源"
```

### 第二步：创建任务
```
任务名称: 测试任务1
任务描述: 这是一个测试任务
任务类型: BACKUP
点击 "创建任务"
```

### 第三步：任务生命周期测试
```
1. 任务ID: 1, 优先级: 5 -> 点击 "调度任务"
2. 任务ID: 1, 分配资源ID: 1 -> 点击 "分配资源"
3. 任务ID: 1 -> 点击 "启动任务"
4. 任务ID: 1 -> 点击 "完成任务"
```

## 📋 功能说明

### 资源管理
- **注册资源**: 向系统注册新的设备资源
- **标记故障**: 将资源标记为故障状态
- **恢复资源**: 从故障状态恢复资源
- **移除资源**: 从系统中移除资源

### 任务管理
- **创建任务**: 创建新的任务
- **调度任务**: 将任务加入调度队列
- **分配资源**: 为任务分配执行资源
- **启动任务**: 开始执行任务
- **完成任务**: 标记任务完成
- **标记失败**: 标记任务执行失败
- **重试任务**: 重新执行失败的任务
- **取消任务**: 取消未完成的任务

### 系统监控
- **实时状态**: 显示任务和资源的实时统计
- **事件追踪**: 记录所有系统事件
- **健康检查**: 监控系统运行状态

## 🔧 API 端点

### 任务相关
- POST /taskAggregate/create - 创建任务
- POST /taskAggregate/schedule - 调度任务
- POST /taskAggregate/assign - 分配任务
- POST /taskAggregate/start - 启动任务
- POST /taskAggregate/finish - 完成任务
- POST /taskAggregate/fail - 任务失败
- POST /taskAggregate/retry - 重试任务
- POST /taskAggregate/cancel - 取消任务

### 资源相关
- POST /deviceResourceAggregate/register - 注册资源
- POST /deviceResourceAggregate/occupy - 占用资源
- POST /deviceResourceAggregate/release - 释放资源
- POST /deviceResourceAggregate/fail - 标记资源故障
- POST /deviceResourceAggregate/recover - 恢复资源
- POST /deviceResourceAggregate/remove - 移除资源

### 系统监控
- GET /test/redis-status - 获取系统状态
- GET /test/health - 健康检查
- GET /test/clear-all - 清空测试数据

## 🎯 测试场景

### 场景1：正常任务流程
1. 注册资源 (ID: 1, 类型: DRIVE)
2. 创建任务 (名称: "光盘备份任务")
3. 调度任务 (优先级: 5)
4. 分配资源 (资源ID: 1)
5. 启动任务
6. 完成任务

### 场景2：任务失败重试
1. 创建任务
2. 调度并分配资源
3. 启动任务
4. 标记任务失败
5. 重试任务

### 场景3：资源故障处理
1. 注册资源
2. 标记资源故障
3. 恢复资源

## 📊 数据结构

### Redis 键模式
- `taskAggregate:{id}` - 任务数据
- `deviceResourceAggregate:{id}` - 资源数据
- `event:{id}` - 事件数据
- `taskAggregate:status:{STATUS}` - 任务状态索引
- `deviceResourceAggregate:type:{TYPE}:idle` - 空闲资源索引

## ⚠️ 注意事项

1. **ID管理**: 任务ID由系统自动生成，资源ID需要手动指定
2. **状态流转**: 严格按照业务规则进行状态转换
3. **资源分配**: 只能将空闲资源分配给任务
4. **数据清理**: 测试完成后可使用"清空数据"功能重置系统

## 🐛 故障排除

1. **Redis连接失败**: 检查Redis服务是否启动
2. **API调用失败**: 检查网络连接和服务状态
3. **状态异常**: 检查业务规则和数据一致性

## 📝 开发说明

- 前端: 纯HTML + JavaScript + CSS
- 后端: Spring Boot + Redis
- 架构: DDD + CQRS + Event Sourcing
- 存储: Redis (内存数据库)