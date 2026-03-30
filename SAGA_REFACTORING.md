# DDD + Saga模式重构说明

## 核心思想转变

### ❌ 错误的设备驱动设计
- 光驱聚合 + 机械手聚合 + 光盘聚合
- 设备之间强耦合，状态难以收敛
- 没有明确的业务边界

### ✅ 正确的任务驱动设计  
- **BurnProcessAggregate**: 核心业务聚合，管理完整流程状态
- **设备实体**: Drive、Disc、Robot 作为资源，被任务调用
- **Saga**: 监听事件，调用设备服务，推进流程

## 业务流程：移盘 → 按队列刻录 → 还盘

## 改造内容

### 1. 原有模式 vs Saga模式

**原有模式 (BurnTaskEventListener):**
- 简单的事件监听和命令触发
- 缺乏步骤验证和错误处理
- 紧耦合的流程控制

**Saga模式 (BurnTaskProcessManager):**
- 明确的步骤验证
- 完善的补偿逻辑
- 松耦合的流程管理

### 2. 新增文件

#### 流程管理器
- `BurnTaskProcessManager.java` - 基础Saga流程管理器
- `EnhancedBurnTaskProcessManager.java` - 增强版Saga流程管理器

#### 服务接口
- `RobotService.java` - 机器人服务接口
- `TaskService.java` - 任务服务接口

#### 服务实现
- `RobotServiceImpl.java` - 机器人服务实现
- `TaskServiceImpl.java` - 任务服务实现

#### 事件
- `DiscFetchedEvent.java` - 取盘完成事件

### 3. 核心改进

#### 步骤验证
```java
// 验证步骤合法性
if (event.step() != BurnStep.FETCH_DISC) {
    log.warn("步骤不匹配，期望: {}, 实际: {}", BurnStep.FETCH_DISC, event.step());
    return;
}
```

#### 补偿逻辑
```java
private void executeCompensation(BurnTaskFailedEvent event) {
    BurnStep failedStep = event.step();
    
    switch (failedStep) {
        case BURN, VERIFY -> {
            // 如果在刻录或校验阶段失败，需要还盘
            ReturnDiscCommand compensateCommand = new ReturnDiscCommand(event.taskId());
            returnDiscCommandHandler.handle(compensateCommand);
        }
        // ... 其他补偿逻辑
    }
}
```

#### 服务分离
- **TaskAggregate**: 负责任务状态和步骤合法性
- **Saga**: 负责监听事件和触发下一步动作
- **RobotService**: 负责具体的机器人操作
- **TaskService**: 负责任务状态管理

### 4. 使用方式

#### 基础版本
```java
@Component
public class BurnTaskProcessManager {
    // 使用现有的CommandHandler
    // 添加步骤验证和基础补偿逻辑
}
```

#### 增强版本
```java
@Component  
public class EnhancedBurnTaskProcessManager {
    // 集成RobotService和TaskService
    // 完整的补偿逻辑和错误处理
}
```

### 5. 配置说明

根据项目需要选择使用：

1. **仅使用BurnTaskProcessManager**: 
   - 注释掉原有的BurnTaskEventListener
   - 保持现有的CommandHandler结构

2. **使用EnhancedBurnTaskProcessManager**:
   - 实现RobotService和TaskService接口
   - 配置相应的Bean

### 6. 迁移步骤

1. 备份原有的BurnTaskEventListener
2. 根据需要选择基础版或增强版Saga管理器
3. 配置相应的服务实现
4. 测试流程完整性
5. 验证补偿逻辑

## 优势

1. **清晰的职责分离**: TaskAggregate专注状态管理，Saga专注流程控制
2. **完善的错误处理**: 每个步骤都有相应的补偿逻辑
3. **更好的可维护性**: 流程逻辑集中管理，易于修改和扩展
4. **强类型安全**: 明确的步骤验证，避免非法状态转换