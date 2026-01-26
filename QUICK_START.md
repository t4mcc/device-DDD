# 🚀 设备任务管理系统 - 快速启动指南

## 📋 前置条件

1. **Java 17+** - 确保已安装Java 17或更高版本
2. **Redis服务器** - 确保Redis服务正在运行
   ```bash
   # Windows (如果使用Redis for Windows)
   redis-server.exe
   
   # Linux/Mac
   redis-server
   ```
3. **Maven** - 用于构建项目

## 🏃‍♂️ 启动步骤

### 1. 启动Redis服务
```bash
# 检查Redis是否运行
redis-cli ping
# 应该返回: PONG
```

### 2. 启动应用程序
```bash
# 在项目根目录执行
mvn spring-boot:run -pl device-job-app
```

### 3. 访问测试页面
打开浏览器访问: **http://localhost:8081**

## 🎯 快速测试流程

### 步骤1: 注册资源
- 资源ID: `1`
- 资源类型: `DRIVE`
- 点击 **"注册资源"**

### 步骤2: 创建任务
- 任务名称: `测试任务`
- 任务描述: `这是一个测试任务`
- 任务类型: `BACKUP`
- 点击 **"创建任务"**

### 步骤3: 执行任务流程
1. 任务ID: `1`, 优先级: `5` → 点击 **"调度任务"**
2. 任务ID: `1`, 分配资源ID: `1` → 点击 **"分配资源"**
3. 任务ID: `1` → 点击 **"启动任务"**
4. 任务ID: `1` → 点击 **"完成任务"**

### 步骤4: 查看结果
点击 **"刷新状态"** 查看系统统计信息

## 🔧 配置说明

### 应用配置 (application.yml)
```yaml
server:
  port: 8081  # 应用端口

spring:
  data:
    redis:
      host: localhost  # Redis主机
      port: 6379      # Redis端口
```

### Redis配置检查
```bash
# 检查Redis配置
redis-cli config get "*"

# 检查Redis内存使用
redis-cli info memory
```

## 📊 系统监控端点

- **系统状态**: http://localhost:8081/test/redis-status
- **健康检查**: http://localhost:8081/test/health
- **清空数据**: http://localhost:8081/test/clear-all

## 🐛 常见问题

### 1. 端口被占用
```bash
# 检查8081端口是否被占用
netstat -ano | findstr :8081

# 或者修改application.yml中的端口号
server:
  port: 8082
```

### 2. Redis连接失败
```bash
# 检查Redis服务状态
redis-cli ping

# 如果Redis未启动，启动Redis服务
redis-server
```

### 3. 任务创建失败
- 检查任务名称是否为空
- 查看控制台日志获取详细错误信息

### 4. 资源分配失败
- 确保资源已注册且状态为IDLE
- 确保任务状态为READY

## 📝 日志查看

应用启动后，可以在控制台看到以下日志：
```
INFO  - Started DeviceJobApplication in X.XXX seconds
DEBUG - Redis connection established
INFO  - Task management system ready on port 8081
```

## 🎉 成功标志

当你看到以下内容时，说明系统运行正常：
1. ✅ 浏览器能正常访问 http://localhost:8081
2. ✅ 页面显示"设备任务管理系统"
3. ✅ 点击"刷新状态"能看到Redis连接正常
4. ✅ 能成功注册资源和创建任务

## 🔄 重置系统

如需重置所有测试数据：
1. 点击页面上的 **"清空数据"** 按钮
2. 或者直接清空Redis: `redis-cli FLUSHDB`

---

🎯 **现在你可以开始测试设备任务管理系统了！**