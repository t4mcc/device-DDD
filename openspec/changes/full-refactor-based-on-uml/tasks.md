## 1. 准备工作

- [x] 1.1 创建统一的Task聚合根类
- [x] 1.2 创建TaskType枚举（BURN, SCAN, MIGRATE）
- [x] 1.3 创建TaskStatus枚举（CREATED, PENDING, EXECUTING, COMPLETED, FAILED, CANCELLED）
- [x] 1.4 创建TaskStep枚举（INIT, ALLOCATING, MOVING, EXECUTING, RETURNING, COMPLETED）
- [x] 1.5 创建TaskId值对象

## 2. 策略模式实现

- [x] 2.1 创建ResourceAllocationStrategy接口
- [x] 2.2 创建AllocationCommand值对象
- [x] 2.3 创建AllocationResult值对象
- [x] 2.4 实现ManualAssignStrategy类
- [x] 2.5 实现AutoDiscoveryStrategy类
- [x] 2.6 创建StrategyFactory类

## 3. Saga编排实现

- [x] 3.1 创建Saga接口
- [x] 3.2 创建BurnSagaContext值对象
- [x] 3.3 创建ScanSagaContext值对象
- [x] 3.4 创建MigrateSagaContext值对象
- [x] 3.5 实现BurnSaga类
- [x] 3.6 实现ScanSaga类
- [x] 3.7 实现MigrateSaga类
- [x] 3.8 创建TaskDispatcher类

## 4. 补偿机制实现

- [x] 4.1 创建Compensation接口
- [x] 4.2 创建CompensationRegistry类
- [x] 4.3 实现RetryPolicy类
- [x] 4.4 实现AlarmService类
- [x] 4.5 创建TaskTimeout检测机制

## 5. 事件标准化

- [x] 5.1 创建TaskEvent基类
- [x] 5.2 创建TaskStartedEvent类
- [x] 5.3 创建TaskCompletedEvent类
- [x] 5.4 创建TaskFailedEvent类
- [x] 5.5 创建TaskCancelledEvent类
- [ ] 5.6 更新现有事件以继承TaskEvent

## 6. 领域层重构

- [x] 6.1 更新Task聚合以支持新的状态机
- [x] 6.2 更新Task聚合以支持步骤跟踪
- [x] 6.3 创建TaskRepository接口
- [x] 6.4 更新DeviceExecution端口以适配新的Saga编排
- [x] 6.5 更新现有命令以适配新的Task聚合

## 7. 用例层重构

- [x] 7.1 创建StartTaskUseCase实现（统一入口）
- [x] 7.2 创建CancelTaskUseCase实现
- [x] 7.3 创建RetryTaskUseCase实现
- [ ] 7.4 更新现有StartBurnUseCase适配新架构
- [ ] 7.5 更新现有StartScanUseCase适配新架构
- [ ] 7.6 更新现有StartMigrateUseCase适配新架构

## 8. 基础设施层重构

- [x] 8.1 实现TaskRepositoryImpl类
- [x] 8.2 实现TaskConverter类
- [x] 8.3 更新DeviceExecutionAdapter以适配新的Saga编排
- [ ] 8.4 实现ManualAssignStrategy的Spring Bean注册
- [ ] 8.5 实现AutoDiscoveryStrategy的Spring Bean注册

## 9. 触发层重构

- [x] 9.1 创建TaskControllerV2（统一任务API）
- [x] 9.2 添加创建任务端点（POST /api/v2/tasks）
- [x] 9.3 添加取消任务端点（POST /api/v2/tasks/{id}/cancel）
- [x] 9.4 添加重试任务端点（POST /api/v2/tasks/{id}/retry）
- [ ] 9.5 更新现有Controller适配新架构

## 10. 测试和验证

- [x] 10.1 添加Task聚合单元测试
- [x] 10.2 添加策略模式单元测试
- [ ] 10.3 添加集成测试（完整流程）
- [ ] 10.4 性能测试和优化
- [ ] 10.5 验证编译通过
