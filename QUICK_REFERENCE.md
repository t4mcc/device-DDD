# 综合任务（ComposeTask）- 快速参考指南

## 📚 核心类一览

### 聚合根
| 类名 | 位置 | 说明 |
|------|------|------|
| `ComposeTask` | `domain/model/aggregate/` | 综合任务聚合根 |

### 命令 (Commands)
| 命令名 | 位置 | 说明 |
|--------|------|------|
| `CreateDeviceCommand` | `domain/command/compose/` | 创建任务并添加设备 |
| `AddDriveCommand` | `domain/command/compose/` | 为任务添加光驱 |
| `AddDiscCommand` | `domain/command/compose/` | 为任务添加光盘 |

### 事件 (Domain Events)
| 事件名 | 位置 | 何时触发 |
|--------|------|---------|
| `ComposeTaskCreatedEvent` | `domain/event/compose/` | 任务创建时 |
| `DeviceAddedEvent` | `domain/event/compose/` | 添加设备时 |
| `DriveAddedEvent` | `domain/event/compose/` | 添加光驱时 |
| `DiscAddedEvent` | `domain/event/compose/` | 添加光盘时 |

### 应用服务
| 服务名 | 位置 | 说明 |
|--------|------|------|
| `ComposeTaskApplicationService` | `application/service/` | 处理综合任务命令 |

### 测试类
| 测试类名 | 位置 | 覆盖率 |
|---------|------|--------|
| `ComposeTaskTest` | `domain/model/aggregate/` (test) | 15个测试用例 |

## 🔄 工作流程

```
开始
  │
  ├─→ CreateDeviceCommand
  │   └─→ ComposeTask.create()
  │   └─→ 发布事件: ComposeTaskCreatedEvent, DeviceAddedEvent
  │
  ├─→ AddDriveCommand
  │   └─→ ComposeTask.addDrive()
  │   └─→ 发布事件: DriveAddedEvent
  │
  ├─→ AddDiscCommand
  │   └─→ ComposeTask.addDisc()
  │   └─→ 发布事件: DiscAddedEvent
  │
  └─→ ComposeTask.complete()
      └─→ 任务完成 ✓
```

## 🎯 关键字段

### TaskId
- **类型**: 值对象
- **说明**: 唯一标识一个综合任务
- **创建**: `TaskId.of(Long value)`

### DeviceId
- **类型**: 值对象
- **说明**: 唯一标识一个设备
- **创建**: `DeviceId.of(Long value)`

### DriveId
- **类型**: 值对象
- **说明**: 唯一标识一个光驱
- **创建**: `DriveId.of(Long value)`

### DiscId
- **类型**: 值对象
- **说明**: 唯一标识一个光盘
- **创建**: `DiscId.of(Long value)`

### TaskStatus
- **PENDING**: 待处理
- **PROCESSING**: 处理中
- **COMPLETED**: 已完成
- **FAILED**: 已失败

## 💡 代码片段

### 基本使用
```java
// 注入服务
@Autowired
private ComposeTaskApplicationService service;

// 创建任务
CreateDeviceCommand cmd = new CreateDeviceCommand(
    TaskId.of(123L),
    DeviceId.of(456L),
    TaskType.COMPOSITE
);
service.handle(cmd);

// 添加光驱
AddDriveCommand driveCmd = new AddDriveCommand(
    TaskId.of(123L),
    DriveId.of(789L)
);
service.handle(driveCmd);

// 添加光盘
AddDiscCommand discCmd = new AddDiscCommand(
    TaskId.of(123L),
    DiscId.of(999L)
);
service.handle(discCmd);
```

### 事件监听
```java
@Component
public class ComposeTaskListener {
    
    @EventListener
    public void onDeviceAdded(DeviceAddedEvent event) {
        System.out.println("设备已添加: " + event.deviceId());
    }
    
    @EventListener
    public void onDriveAdded(DriveAddedEvent event) {
        System.out.println("光驱已添加: " + event.driveId());
    }
    
    @EventListener
    public void onDiscAdded(DiscAddedEvent event) {
        System.out.println("光盘已添加: " + event.discId());
    }
}
```

## ✅ 验证规则

| 规则 | 验证 | 异常信息 |
|------|------|---------|
| 只能添加一个设备 | `addDevice()` 检查 | "设备已添加，当前设备ID：xxx" |
| 必须先有设备才能添加光驱 | `addDrive()` 验证 | "必须先添加设备信息" |
| 只能添加一个光驱 | `addDrive()` 检查 | "光驱已添加，当前光驱ID：xxx" |
| 必须先有光驱才能添加光盘 | `addDisc()` 验证 | "必须先添加光驱信息" |
| 只能添加一个光盘 | `addDisc()` 检查 | "光盘已添加，当前光盘ID：xxx" |
| 完成的任务不能修改 | 所有修改方法 | "任务已结束，无法修改，当前状态：xxx" |

## 📊 事件属性

### ComposeTaskCreatedEvent
```json
{
  "taskId": "TaskId对象",
  "taskType": "TaskType.COMPOSITE"
}
```

### DeviceAddedEvent
```json
{
  "taskId": "TaskId对象",
  "deviceId": "DeviceId对象"
}
```

### DriveAddedEvent
```json
{
  "taskId": "TaskId对象",
  "deviceId": "DeviceId对象",
  "driveId": "DriveId对象"
}
```

### DiscAddedEvent
```json
{
  "taskId": "TaskId对象",
  "deviceId": "DeviceId对象",
  "driveId": "DriveId对象",
  "discId": "DiscId对象"
}
```

## 🧪 测试命令

```bash
# 运行所有测试
mvn test -Dtest=ComposeTaskTest

# 运行特定测试
mvn test -Dtest=ComposeTaskTest#testCreateComposeTask

# 生成测试覆盖率报告
mvn test jacoco:report
```

## 📖 相关文档

- 📘 [详细使用指南](./ComposeTask-Usage-Guide.md)
- 📋 [完成总结](./COMPOSE_TASK_COMPLETION_SUMMARY.md)

## 🔗 相关类

### 依赖的值对象
- `TaskId` - 任务标识符
- `DeviceId` - 设备标识符
- `DriveId` - 光驱标识符
- `DiscId` - 光盘标识符

### 相关常量
- `TaskType` - 任务类型枚举 (BURN, MIGRATE_BACK, **COMPOSITE**, CLEAN)
- `TaskStatus` - 任务状态枚举 (PENDING, PROCESSING, COMPLETED, FAILED)

## 🚨 常见问题

**Q: 如何在尚未添加设备的情况下添加光驱？**
A: 会抛出 `IllegalStateException`。必须遵循顺序：设备 → 光驱 → 光盘

**Q: 能否添加多个设备？**
A: 不能。每个任务只能关联一个设备。

**Q: 如何处理错误的任务？**
A: 调用 `composeTask.recordError(errorCode, errorReason)` 方法。

**Q: 如何查询任务状态？**
A: 使用 getter 方法：
- `getTaskId()` - 获取任务ID
- `getStatus()` - 获取任务状态
- `getDeviceId()` - 获取设备ID
- `getDriveId()` - 获取光驱ID
- `getDiscId()` - 获取光盘ID
- `getErrorCode()` - 获取错误代码
- `getErrorReason()` - 获取错误原因

## 📞 联系方式

如有问题或建议，请联系：dxy@example.com

---

**最后更新**: 2026年4月26日 | **版本**: 1.0
