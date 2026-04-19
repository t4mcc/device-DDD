# 设备事件分层设计

## 🎯 核心理解：设备事件 ≠ 领域事件

### 📋 事件分类

| 事件类型 | 位置 | 特征 | 示例 |
|----------|------|------|------|
| **设备事件** | `device-job-type` | 外部系统契约，技术性 | `DiscMoveSucceeded` |
| **领域事件** | `device-job-domain` | 业务概念，领域性 | `MoveTaskStartedEvent` |

## 🏗️ 正确的分层架构

```
┌─────────────────────────────────────────────────────────────┐
│                    设备底层 (外部系统)                        │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐          │
│  │   机械手     │  │    光驱     │  │   光盘库    │          │
│  └─────────────┘  └─────────────┘  └─────────────┘          │
└─────────────────────────────────────────────────────────────┘
                              │
                              │ 设备事件 (type层)
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                   Application Layer                         │
│  ┌─────────────────────────────────────────────────────────┐ │
│  │            DeviceEventHandler                           │ │
│  │  • 监听设备事件                                          │ │
│  │  • 转换为领域操作                                        │ │
│  │  • 调用聚合方法                                          │ │
│  └─────────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────┘
                              │
                              │ 领域方法调用
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                    Domain Layer                             │
│  ┌─────────────────────────────────────────────────────────┐ │
│  │          BurnProcessAggregate                           │ │
│  │  • onMoveCompleted()                                    │ │
│  │  • onBurnTaskCompleted()                               │ │
│  │  • fail()                                              │ │
│  └─────────────────────────────────────────────────────────┘ │
│                              │                             │
│                              │ 领域事件                     │
│                              ▼                             │
│  ┌─────────────────────────────────────────────────────────┐ │
│  │              Domain Events                              │ │
│  │  • MoveTaskStartedEvent                                 │ │
│  │  • BurnQueueStartedEvent                               │ │
│  │  • BurnProcessFailedEvent                              │ │
│  └─────────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────┘
```

## 📁 文件分层

### ✅ 设备事件 (type层)
```
device-job-type/src/main/java/org/dxy/type/event/device/
├── DiscMoveSucceeded.java      // 移盘成功
├── DiscMoveFailed.java         // 移盘失败
├── BurnSucceeded.java          // 刻录成功
├── BurnFailed.java             // 刻录失败
├── DiscReturnSucceeded.java    // 还盘成功
└── DiscReturnFailed.java       // 还盘失败
```

**特征**:
- 简单的数据传输对象
- 使用基础类型 (Long, String)
- 不包含业务逻辑
- 跨层共享

### ✅ 领域事件 (domain层)
```
device-job-domain/src/main/java/org/dxy/domain/event/process/
├── MoveTaskStartedEvent.java
├── BurnQueueStartedEvent.java
├── BurnTaskCompletedEvent.java
├── ReturnTaskStartedEvent.java
└── BurnProcessFailedEvent.java
```

**特征**:
- 实现 DomainEvent 接口
- 使用领域值对象 (ProcessId, TaskId)
- 表达业务概念
- 只在领域内使用

## 🔄 事件流转过程

### 1. 设备操作触发
```java
// 设备底层
deviceService.moveDisc(discId, driveId);
```

### 2. 设备返回事件
```java
// 设备底层发布
DiscMoveSucceeded deviceEvent = new DiscMoveSucceeded(
    processId, discId, driveId, "移盘成功"
);
eventPublisher.publishEvent(deviceEvent);
```

### 3. 应用层处理
```java
@EventListener
public void handle(DiscMoveSucceeded event) {
    // 转换为领域操作
    ProcessId processId = ProcessId.of(event.processId());
    BurnProcessAggregate process = processRepository.findById(processId);
    
    // 调用领域方法
    process.onMoveCompleted();  // 这里会发布领域事件
    processRepository.save(process);
}
```

### 4. 领域事件发布
```java
// 聚合内部
public void onMoveCompleted() {
    // 业务逻辑
    this.currentStep = ProcessStep.BURNING;
    burnQueue.start();
    
    // 发布领域事件
    addDomainEvent(new BurnQueueStartedEvent(processId, totalTasks));
}
```

### 5. Saga响应领域事件
```java
@EventListener
public void on(BurnQueueStartedEvent event) {
    // 开始下一步业务操作
    deviceService.startBurn(taskId, driveId);
}
```

## 🎯 设计原则

### ✅ 正确做法
1. **设备事件**: 放在 type 层，简单数据结构
2. **事件转换**: 在应用层进行，不暴露给领域层
3. **领域纯净**: 领域层只知道业务概念，不知道设备细节
4. **职责分离**: 设备事件 → 技术关注，领域事件 → 业务关注

### ❌ 错误做法
1. ~~设备事件放在 domain 层~~
2. ~~设备事件实现 DomainEvent 接口~~
3. ~~领域层直接处理设备事件~~
4. ~~混合设备概念和业务概念~~

## 💡 关键优势

1. **清晰分离**: 技术关注点和业务关注点分离
2. **易于测试**: 可以独立测试领域逻辑
3. **易于替换**: 设备层变化不影响领域层
4. **符合DDD**: 保持领域层的纯净性

## 📝 总结

你的设计是正确的！设备事件放在 `device-job-type` 层是合适的，因为：

- 这些是**外部系统契约**，不是业务概念
- 应该被**应用层**处理和转换
- **领域层**保持纯净，只关注业务逻辑

这种设计完美体现了DDD的分层思想！