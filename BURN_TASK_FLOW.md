# 自动化刻录任务流程说明

## 概述
本系统实现了完全自动化的光盘刻录任务流程。用户只需创建任务，系统会通过事件驱动机制自动完成移盘、刻录、校验、还盘等所有步骤。

## 架构设计
采用 DDD（领域驱动设计）+ 事件驱动架构：
- **Domain Layer**: 包含业务逻辑和领域模型
- **Application Layer**: 应用服务、命令处理器和事件监听器
- **Infrastructure Layer**: 数据持久化实现
- **Trigger Layer**: HTTP 接口控制器

## 🔄 自动化流程

### 事件驱动链路
```
创建任务 → BurnTaskCreatedEvent → 自动开始任务 → BurnTaskStartedEvent → 自动移盘 
    ↓
DiscMovedEvent → 自动开始刻录 → BurnStartedEvent → 自动完成刻录 → BurnCompletedEvent 
    ↓
自动完成校验 → VerifyCompletedEvent → 自动还盘 → DiscReturnedEvent → 任务完成
```

### 详细步骤

1. **用户创建任务** 
   - API: `POST /api/burn-task/create`
   - 触发: `BurnTaskCreatedEvent`

2. **系统自动开始任务** (监听 BurnTaskCreatedEvent)
   - 状态: PENDING → RUNNING
   - 步骤: INIT → FETCH_DISC
   - 触发: `BurnTaskStartedEvent`

3. **系统自动移盘** (监听 BurnTaskStartedEvent)
   - 步骤: FETCH_DISC → LOAD_DISC
   - 模拟延迟: 1秒
   - 触发: `DiscMovedEvent`

4. **系统自动开始刻录** (监听 DiscMovedEvent)
   - 步骤: LOAD_DISC → BURN
   - 模拟延迟: 1秒
   - 触发: `BurnStartedEvent`

5. **系统自动完成刻录** (监听 BurnStartedEvent)
   - 步骤: BURN → VERIFY
   - 模拟刻录时间: 3秒
   - 触发: `BurnCompletedEvent`

6. **系统自动完成校验** (监听 BurnCompletedEvent)
   - 步骤: VERIFY → RETURN_DISC
   - 模拟校验时间: 2秒
   - 触发: `VerifyCompletedEvent`

7. **系统自动还盘** (监听 VerifyCompletedEvent)
   - 步骤: RETURN_DISC → FINISHED
   - 状态: RUNNING → SUCCESS
   - 模拟延迟: 1秒
   - 触发: `DiscReturnedEvent`

## 核心组件

### 事件监听器
- `BurnTaskEventListener`: 监听所有刻录任务事件，自动触发下一步操作

### 命令处理器
- `CreateBurnTaskCommandHandler`: 创建任务并发布事件
- `StartBurnTaskCommandHandler`: 开始任务并发布事件
- `MoveDiscCommandHandler`: 移盘操作并发布事件
- `StartBurnCommandHandler`: 开始刻录并发布事件
- `CompleteBurnCommandHandler`: 完成刻录并发布事件
- `CompleteVerifyCommandHandler`: 完成校验并发布事件
- `ReturnDiscCommandHandler`: 还盘操作并发布事件

### 领域事件
- `BurnTaskCreatedEvent`: 任务创建
- `BurnTaskStartedEvent`: 任务开始
- `DiscMovedEvent`: 移盘完成
- `BurnStartedEvent`: 开始刻录
- `BurnCompletedEvent`: 刻录完成
- `VerifyCompletedEvent`: 校验完成
- `DiscReturnedEvent`: 还盘完成
- `BurnTaskFailedEvent`: 任务失败

## 使用方式

### 1. 启动应用
```bash
mvn spring-boot:run
```

### 2. 访问自动化测试页面
打开浏览器访问: `http://localhost:8080/burn-task.html`

### 3. 创建任务并观察自动化流程
1. 输入任务ID、光盘ID、光驱ID
2. 点击"创建并自动执行刻录任务"
3. 观察控制台日志，查看自动化流程执行过程

### 4. 直接调用API
```bash
# 创建任务（会自动执行完整流程）
curl -X POST "http://localhost:8080/api/burn-task/create?taskId=BURN_001&discId=1001&driveId=2001"
```

## 日志监控
系统会在控制台输出详细的执行日志：
```
监听到刻录任务创建事件，任务ID: BURN_001
监听到刻录任务开始事件，任务ID: BURN_001，开始移盘
监听到移盘完成事件，任务ID: BURN_001，开始刻录
监听到刻录开始事件，任务ID: BURN_001，模拟刻录过程
监听到刻录完成事件，任务ID: BURN_001，开始校验
监听到校验完成事件，任务ID: BURN_001，开始还盘
监听到还盘完成事件，任务ID: BURN_001，刻录任务完成
```

## 优势特点

1. **完全自动化**: 用户只需创建任务，无需手动干预
2. **事件驱动**: 松耦合的事件驱动架构，易于扩展
3. **实时监控**: 详细的日志输出，便于监控和调试
4. **模拟真实**: 包含真实的时间延迟模拟
5. **错误处理**: 完善的异常处理和失败事件

## 扩展点
- 可以添加更复杂的业务规则
- 可以集成真实的硬件设备接口
- 可以添加任务队列和并发控制
- 可以实现数据库持久化
- 可以添加Web Socket实时推送