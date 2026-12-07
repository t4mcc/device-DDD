## 1. 领域模型

- [x] 1.1 新增 `ProcessId` 值对象，并确认 `Process` 聚合使用 Long 主键映射到 `process_record.id`
- [x] 1.2 新增 sealed `ProcessSpec` 接口，声明 `type()` 与五个 permits 实现
- [x] 1.3 新增 `BurnProcessSpec`、`ScanProcessSpec`、`MoveProcessSpec`、`FetchProcessSpec`、`FlipProcessSpec`，字段与现有五个聚合一一对应
- [x] 1.4 新增 `Process` 聚合：持有 `ProcessId`、`TaskId`、`ProcessSpec`、`ProcessStatus`、`attemptCount`
- [x] 1.5 在 `Process` 中实现 `create`、`load`、`complete`、`fail`、`cancel`、`markUnknown`、`requireManual` 与 `getProcessType()`
- [x] 1.6 在 `Process` 中集中实现状态迁移与幂等规则：重复同状态终态不报错，冲突终态抛出领域异常
- [x] 1.7 删除 `Burn`、`Scan`、`Move`、`Fetch`、`Flip` 五个聚合类
- [x] 1.8 删除 `BurnId`、`ScanId`、`MoveId`、`FetchId`、`FlipId` 五个 ID 值对象
- [x] 1.9 将 `ProcessRepository` 收敛为 `save(Process)`，保留 `hasRunning` 与 `existsByTaskId`

## 2. 基础设施映射

- [x] 2.1 将 `ProcessConverter` 改为单一 `toPO(Process)`，按 `ProcessSpec` 写入 `process_record` 业务列
- [x] 2.2 将 `ProcessConverter` 改为单一 `toDomain(ProcessPO)`，按 `process_type` 构造对应规格并调用 `Process.load`
- [x] 2.3 将 `ProcessRepositoryImpl` 的五个 `save` 重载合并为 `save(Process)`
- [x] 2.4 确认 `ProcessPO` 字段与 `process_record` 表无需变更，`attemptCount` 正常读写
- [x] 2.5 确认 `hasRunning` 只统计 `RUNNING`，`existsByTaskId` 仍按 `task_id + process_type` 判断

## 3. 应用层适配

- [x] 3.1 改造 `BurnProcessManager`：用 `BurnProcessSpec` 创建 `Process` 并保存
- [x] 3.2 改造 `BurnTaskFinalizer`：接收通用 `Process`，调用状态方法后保存
- [x] 3.3 改造 `ScanProcessManager`：用 `ScanProcessSpec` 创建 `Process` 并保存
- [x] 3.4 改造 `ScanTaskFinalizer`：接收通用 `Process`，调用状态方法后保存
- [x] 3.5 改造 `MoveProcessManager`：用 `MoveProcessSpec` 创建 `Process`，保留现有位置可为空的启动语义
- [x] 3.6 改造 `FetchProcessManager`：用 `FetchProcessSpec` 创建 `Process`，保持回迁流程阶段不变
- [x] 3.7 搜索并清理代码中残留的 `Burn`/`Scan`/`Move`/`Fetch`/`Flip` 聚合类型、五个流程 ID 与五个 `save` 重载引用，确认仅剩流程类型枚举与 PO 字段
- [x] 3.8 确认 manager、executor、handler、TaskScheduler 的分层和调度行为不变

## 4. 验证

- [x] 4.1 运行 `.\mvnw.cmd -pl device-job-app -am -DskipTests compile`，确认全 reactor 编译通过
- [x] 4.2 为 `Process` 补充状态迁移测试：完成、重复完成、完成后失败、结果未知、转人工
- [x] 4.3 为 `ProcessConverter` 补充五类规格的 PO 往返映射测试
- [x] 4.4 确认仓库中不存在受影响的 manager/finalizer 测试；当前新增测试集中覆盖聚合与转换器
- [x] 4.5 运行 `openspec.cmd validate unify-process-aggregate --strict`
- [x] 4.6 启动后端确认 Spring 装配、流程 manager 加载和 `process_record` 映射正常；完整 BURN/SCAN/MOVE/FETCH 硬件流程需在设备环境联调
