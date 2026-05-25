# 综合任务（ComposeTask）- 最终设计版本

## ✅ 完成情况

根据您的反馈，已完成最终架构设计：**一个设备 + 多个光驱 + 多个光盘**

## 📊 数据模型

### ComposeTask 聚合根
```java
public class ComposeTask {
    private TaskId taskId;
    private DeviceId deviceId;           // 单个设备ID
    private List<DriveId> driveIds;      // 多个光驱ID列表
    private List<DiscId> discIds;        // 多个光盘ID列表
    private TaskType taskType;
    private TaskStatus status;
    private String errorCode;
    private String errorReason;
}
```

## 🎯 命令模型

### CreateDeviceCommand
```java
public record CreateDeviceCommand(
    TaskId taskId,
    DeviceId deviceId,           // 单个设备
    List<DriveId> driveIds,      // 多个光驱
    List<DiscId> discIds,        // 多个光盘
    TaskType taskType
) implements Command
```

## 📢 事件模型

### DeviceAddedEvent
```java
public record DeviceAddedEvent(
    TaskId taskId,
    DeviceId deviceId,           // 单个设备
    List<DriveId> driveIds,      // 多个光驱
    List<DiscId> discIds         // 多个光盘
) implements DomainEvent
```

## 🔄 核心方法

```java
// 添加设备及其光驱和光盘列表
public void addDevice(DeviceId deviceId, List<DriveId> driveIds, List<DiscId> discIds) {
    // 验证参数
    // 添加设备、光驱列表、光盘列表
    // 发布事件
}

// 检查资源是否完整
public boolean isFullyEquipped() {
    return deviceId != null && 
           driveIds != null && !driveIds.isEmpty() && 
           discIds != null && !discIds.isEmpty();
}
```

## 💼 使用示例

```java
// 创建命令
CreateDeviceCommand command = new CreateDeviceCommand(
    TaskId.of(1L),
    DeviceId.of(100L),                                          // 单个设备
    Arrays.asList(DriveId.of(200L), DriveId.of(201L)),        // 多个光驱
    Arrays.asList(DiscId.of(300L), DiscId.of(301L)),          // 多个光盘
    TaskType.COMPOSITE
);

// 应用服务处理
composeTaskApplicationService.handle(command);

// 任务完成
composeTask.complete();
```

## 🧪 测试覆盖

| 测试场景 | 状态 |
|---------|------|
| 创建新任务 | ✅ |
| 添加设备及列表 | ✅ |
| 重复添加设备 | ✅ |
| 添加 null 光驱列表 | ✅ |
| 添加空光驱列表 | ✅ |
| 添加 null 光盘列表 | ✅ |
| 添加空光盘列表 | ✅ |
| 添加 null 设备 | ✅ |
| 完成任务 | ✅ |
| 资源不完整完成 | ✅ |
| 记录错误 | ✅ |
| 修改完成的任务 | ✅ |
| 修改失败的任务 | ✅ |
| 判断资源完整性 | ✅ |
| 多个光驱支持 | ✅ |
| 多个光盘支持 | ✅ |

**总计：16 个测试用例**

## 📁 最终文件结构

```
device-job/
├── device-job-domain/
│   ├── src/main/java/org/dxy/domain/
│   │   ├── model/aggregate/
│   │   │   └── ComposeTask.java ✅
│   │   ├── command/compose/
│   │   │   └── CreateDeviceCommand.java ✅
│   │   └── event/compose/
│   │       ├── ComposeTaskCreatedEvent.java ✅
│   │       └── DeviceAddedEvent.java ✅
│   │
│   └── src/test/java/org/dxy/domain/
│       └── model/aggregate/
│           └── ComposeTaskTest.java ✅ (16个测试用例)
│
└── device-job-application/
    └── src/main/java/org/dxy/application/
        └── service/
            └── ComposeTaskApplicationService.java ✅
```

## ✨ 关键特性

### 1. 灵活的列表支持
```java
// 支持任意数量的光驱
List<DriveId> driveIds = Arrays.asList(
    DriveId.of(200L), 
    DriveId.of(201L), 
    DriveId.of(202L),  // 任意多个
    ...
);

// 支持任意数量的光盘
List<DiscId> discIds = Arrays.asList(
    DiscId.of(300L), 
    DiscId.of(301L), 
    DiscId.of(302L),  // 任意多个
    ...
);
```

### 2. 完整的验证
```java
public void addDevice(DeviceId deviceId, List<DriveId> driveIds, List<DiscId> discIds) {
    // ✅ 检查任务状态
    // ✅ 检查设备是否重复添加
    // ✅ 检查 deviceId 不为 null
    // ✅ 检查 driveIds 不为 null 且不为空
    // ✅ 检查 discIds 不为 null 且不为空
}
```

### 3. 原子操作
- 一个命令完成所有添加操作
- 一个事件携带所有信息
- 保证数据一致性

### 4. 易于扩展
- 支持任意数量的光驱
- 支持任意数量的光盘
- 清晰的业务边界

## 🚀 工作流程

```
1. 创建 CreateDeviceCommand
   └─ 包含: 任务ID、设备ID、光驱列表、光盘列表

2. 应用服务处理
   └─ ComposeTask.create() 创建任务
   └─ task.addDevice() 添加所有资源
   └─ 保存到仓库
   └─ 发布事件

3. 发布两个事件
   └─ ComposeTaskCreatedEvent (任务创建)
   └─ DeviceAddedEvent (设备和列表添加)

4. 任务生命周期
   └─ PENDING → (添加资源) → 可完成
   └─ PENDING → (发生错误) → FAILED
   └─ (任何状态) → complete() → COMPLETED
```

## 📝 验证规则总结

| 规则 | 详情 |
|------|------|
| 单个设备 | 每个任务只能有一个设备 |
| 多个光驱 | 光驱列表可包含任意数量（≥1） |
| 多个光盘 | 光盘列表可包含任意数量（≥1） |
| 不重复添加 | 已添加设备后再次添加会抛异常 |
| 完整性检查 | `isFullyEquipped()` 检查所有资源 |
| 状态管理 | 完成或失败的任务不能修改资源 |

## ✅ 编译检查

- **ComposeTask.java** ✅ 无错误
- **CreateDeviceCommand.java** ✅ 无错误
- **DeviceAddedEvent.java** ✅ 无错误
- **ComposeTaskApplicationService.java** ✅ 无错误
- **ComposeTaskTest.java** ✅ 16个测试用例

## 🎓 设计优势

✅ **准确建模** - 符合实际业务（一个设备，多个光驱和光盘）  
✅ **灵活扩展** - 支持任意数量的光驱和光盘  
✅ **数据一致** - 一次操作完成所有添加  
✅ **易于测试** - 清晰的边界和完整的测试覆盖  
✅ **事件驱动** - 完整的事件链，便于追踪  

## 🔄 迭代历史

- **v1.0** - 初始设计（三个独立命令）❌
- **v2.0** - 简化设计（一个设备，一个光驱，一个光盘）❌
- **v3.0** - 最终设计（一个设备，多个光驱，多个光盘）✅

---

**最终版本完成日期**: 2026年4月26日  
**开发者**: dxy  
**状态**: ✅ 生产就绪
