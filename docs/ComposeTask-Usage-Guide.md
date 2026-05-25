# 综合任务（ComposeTask）- 添加设备、光驱、光盘信息使用指南

## 概述
综合任务（ComposeTask）是一个聚合根，用于管理设备、光驱和光盘的信息。通过一系列命令，可以逐步为任务添加相关资源信息。

## 核心概念

### 数据模型
- **TaskId**: 任务唯一标识
- **DeviceId**: 设备唯一标识
- **DriveId**: 光驱唯一标识  
- **DiscId**: 光盘唯一标识

### 任务生命周期
1. **创建阶段**: 通过 `CreateDeviceCommand` 创建新任务并添加设备
2. **添加光驱**: 通过 `AddDriveCommand` 为任务添加光驱信息
3. **添加光盘**: 通过 `AddDiscCommand` 为任务添加光盘信息
4. **完成**: 调用 `complete()` 方法标记任务完成

## 使用示例

### 1. 创建综合任务（添加设备）

```java
// 准备命令
CreateDeviceCommand command = new CreateDeviceCommand(
    TaskId.of(1L),           // 任务ID
    DeviceId.of(100L),       // 设备ID
    TaskType.COMPOSITE       // 任务类型：综合任务
);

// 执行命令
composeTaskApplicationService.handle(command);

// 返回的事件: ComposeTaskCreatedEvent、DeviceAddedEvent
```

### 2. 为任务添加光驱

```java
// 准备命令
AddDriveCommand command = new AddDriveCommand(
    TaskId.of(1L),           // 任务ID
    DriveId.of(200L)         // 光驱ID
);

// 执行命令
composeTaskApplicationService.handle(command);

// 返回的事件: DriveAddedEvent
```

### 3. 为任务添加光盘

```java
// 准备命令
AddDiscCommand command = new AddDiscCommand(
    TaskId.of(1L),           // 任务ID
    DiscId.of(300L)          // 光盘ID
);

// 执行命令
composeTaskApplicationService.handle(command);

// 返回的事件: DiscAddedEvent
```

## 领域规则

### 验证规则
1. **设备必须先添加**: 无法在没有设备的情况下添加光驱
2. **光驱必须先添加**: 无法在没有光驱的情况下添加光盘
3. **资源唯一性**: 每个任务只能有一个设备、一个光驱和一个光盘
4. **状态约束**: 任务完成或失败后无法修改资源信息

### 错误处理
```java
try {
    task.addDrive(driveId);
} catch (IllegalStateException e) {
    // 可能的错误：
    // - "必须先添加设备信息"
    // - "光驱已添加，当前光驱ID：xxx"
    // - "任务已结束，无法修改，当前状态：xxx"
}
```

## 事件驱动

### 发布的事件
- **ComposeTaskCreatedEvent**: 综合任务创建时触发
- **DeviceAddedEvent**: 设备添加时触发
- **DriveAddedEvent**: 光驱添加时触发
- **DiscAddedEvent**: 光盘添加时触发

### 事件监听示例
```java
@Component
public class ComposeTaskEventListener {
    
    @EventListener
    public void onDeviceAdded(DeviceAddedEvent event) {
        log.info("设备已添加: 任务ID={}, 设备ID={}", 
            event.taskId(), event.deviceId());
    }
    
    @EventListener
    public void onDriveAdded(DriveAddedEvent event) {
        log.info("光驱已添加: 任务ID={}, 光驱ID={}", 
            event.taskId(), event.driveId());
    }
    
    @EventListener
    public void onDiscAdded(DiscAddedEvent event) {
        log.info("光盘已添加: 任务ID={}, 光盘ID={}", 
            event.taskId(), event.discId());
    }
}
```

## 完整工作流示例

```java
@Service
@RequiredArgsConstructor
public class ComposeTaskWorkflow {
    
    private final ComposeTaskApplicationService service;
    
    public void executeComposeTask(Long deviceId, Long driveId, Long discId) {
        TaskId taskId = TaskId.of(System.currentTimeMillis());
        
        // 第1步：创建任务并添加设备
        service.handle(new CreateDeviceCommand(
            taskId,
            DeviceId.of(deviceId),
            TaskType.COMPOSITE
        ));
        log.info("✓ 设备已添加");
        
        // 第2步：添加光驱
        service.handle(new AddDriveCommand(
            taskId,
            DriveId.of(driveId)
        ));
        log.info("✓ 光驱已添加");
        
        // 第3步：添加光盘
        service.handle(new AddDiscCommand(
            taskId,
            DiscId.of(discId)
        ));
        log.info("✓ 光盘已添加");
        
        log.info("✓ 综合任务所有资源添加完成");
    }
}
```

## 文件结构

新增的文件结构如下：

```
device-job-domain/
├── src/main/java/org/dxy/domain/
│   ├── model/aggregate/
│   │   └── ComposeTask.java          (✓ 已完善)
│   ├── command/compose/
│   │   ├── CreateDeviceCommand.java  (✓ 已更新)
│   │   ├── AddDriveCommand.java      (✓ 新建)
│   │   └── AddDiscCommand.java       (✓ 新建)
│   └── event/compose/
│       ├── ComposeTaskCreatedEvent.java   (✓ 新建)
│       ├── DeviceAddedEvent.java          (✓ 新建)
│       ├── DriveAddedEvent.java           (✓ 新建)
│       └── DiscAddedEvent.java            (✓ 新建)

device-job-application/
├── src/main/java/org/dxy/application/
│   └── service/
│       └── ComposeTaskApplicationService.java  (✓ 新建)
```

## 下一步
- 实现应用服务的命令处理程序（CommandHandler）
- 创建REST接口用于与外部系统交互
- 添加单元测试和集成测试
- 实现事件的持久化和最终一致性处理
