## Context

当前代码库采用DDD + 六边形架构，但领域模型与UML事件风暴设计存在显著差异。现有架构使用Process Manager模式编排流程，Burn/Scan/Migrate作为独立聚合，资源分配逻辑硬编码。UML设计要求统一的Task聚合、策略模式支持两种资源分配方式、Saga编排模式以及补偿机制。

## Goals / Non-Goals

**Goals:**
1. 实现统一的Task聚合，支持Burn/Scan/Migrate任务类型
2. 实现策略模式，支持显式分配和自发现两种资源分配方式
3. 用Saga模式替代Process Manager，支持更灵活的流程编排
4. 实现补偿机制，支持失败时的自动补偿和重试
5. 标准化事件结构，支持Started/Completed/Failed事件模式

**Non-Goals:**
1. 不改变现有的六边形架构基础结构
2. 不改变现有的数据库表结构（仅添加必要字段）
3. 不改变现有的API端点结构（仅添加新端点）
4. 不实现分布式事务（使用最终一致性）

## Decisions

### 1. 统一Task聚合设计
**决策**：创建统一的Task聚合根，支持多种任务类型。
**理由**：UML设计明确要求统一的Task聚合，便于统一任务生命周期管理和状态流转。
**替代方案**：保持Burn/Scan/Migrate独立聚合（已排除，不符合UML设计）。

**实现方案**：
```java
public class Task extends Aggregate<TaskId> {
    private TaskType taskType; // BURN, SCAN, MIGRATE
    private TaskStatus status;
    private DiscId discId;
    private DriveId driveId;
    private Location source;
    private Location target;
    private TaskStep currentStep;
    // ... 其他字段
}
```

### 2. 资源分配策略模式
**决策**：实现ResourceAllocationStrategy接口，支持ManualAssignStrategy和AutoDiscoveryStrategy。
**理由**：UML设计要求支持两种资源分配方式，策略模式提供灵活的扩展性。
**替代方案**：硬编码资源分配逻辑（已排除，不灵活）。

**实现方案**：
```java
public interface ResourceAllocationStrategy {
    AllocationResult allocate(Task task, AllocationCommand command);
}

public class ManualAssignStrategy implements ResourceAllocationStrategy {
    // 显式分配：指定光盘ID和光驱ID
}

public class AutoDiscoveryStrategy implements ResourceAllocationStrategy {
    // 自发现：扫描空白盘和空闲驱
}
```

### 3. Saga编排模式
**决策**：用Saga模式替代Process Manager，实现流程编排和补偿。
**理由**：UML设计要求Saga编排，支持更复杂的流程和补偿机制。
**替代方案**：Process Manager模式（已排除，不符合UML设计）。

**实现方案**：
```java
public interface Saga<T> {
    void start(T context);
    void handleEvent(DomainEvent event, T context);
    void compensate(T context);
}

public class BurnSaga implements Saga<BurnSagaContext> {
    // 刻录流程编排
}
```

### 4. 补偿机制设计
**决策**：实现CompensationRegistry，支持失败时的自动补偿。
**理由**：UML设计要求补偿机制，提高系统可靠性。
**替代方案**：无补偿机制（已排除，不可靠）。

**实现方案**：
```java
public class CompensationRegistry {
    private Map<TaskStep, Compensation> compensations;
    
    public void registerCompensation(TaskStep step, Compensation compensation);
    public void compensate(Task task, TaskStep failedStep);
}
```

### 5. 事件标准化
**决策**：统一事件命名和结构，支持Started/Completed/Failed模式。
**理由**：UML设计要求标准化事件，便于事件处理和监控。
**替代方案**：非标准化事件（已排除，难维护）。

**实现方案**：
```java
public abstract class TaskEvent implements DomainEvent {
    private TaskId taskId;
    private Instant timestamp;
}

public class TaskStartedEvent extends TaskEvent { }
public class TaskCompletedEvent extends TaskEvent { }
public class TaskFailedEvent extends TaskEvent { }
```

## Risks / Trade-offs

### 风险1：数据库迁移复杂性
**风险**：统一Task聚合可能需要复杂的数据库迁移。
**缓解**：分阶段迁移，先添加新表，再逐步迁移数据。

### 风险2：向后兼容性
**风险**：API变更可能破坏现有客户端。
**缓解**：保持现有API端点不变，仅添加新端点。

### 风险3：性能影响
**风险**：Saga编排可能增加系统复杂性和性能开销。
**缓解**：优化Saga实现，使用异步事件处理。

### 风险4：测试覆盖
**风险**：重构可能引入回归缺陷。
**缓解**：保持现有测试通过，逐步添加新测试。

## Migration Plan

### 阶段1：准备阶段
1. 创建新的Task聚合和相关类
2. 实现策略模式接口
3. 实现Saga接口和补偿机制

### 阶段2：迁移阶段
1. 逐步迁移现有Burn/Scan/Migrate逻辑到新Task聚合
2. 更新Process Manager为Saga实现
3. 更新资源分配逻辑使用策略模式

### 阶段3：验证阶段
1. 运行所有现有测试确保兼容性
2. 添加新测试覆盖新功能
3. 性能测试和优化

### 回滚策略
1. 保持旧代码路径可用
2. 使用功能开关控制新旧实现
3. 快速回滚到旧版本

## Open Questions

1. **Saga状态持久化**：Saga状态是否需要持久化到数据库？
2. **分布式Saga**：是否需要支持分布式Saga（跨服务）？
3. **事件存储**：是否需要实现事件存储（Event Sourcing）？
4. **监控和告警**：如何监控Saga执行状态和补偿操作？
5. **性能优化**：如何优化高频任务的Saga执行性能？