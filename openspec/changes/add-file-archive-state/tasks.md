## 1. 领域模型

- [x] 1.1 新增 `FileId` 值对象
- [x] 1.2 新增 `File` 聚合，持有 `fileId`、`logicalDiscId`、`fileSize`、`filePath`、`online`、`archived`
- [x] 1.3 实现 `markArchived`、`markOnlineRemoved`、`markOnlineRestored`，各自幂等
- [x] 1.4 在聚合内约束禁止 `archived=false && online=false`
- [x] 1.5 新增文件状态变更领域事件
- [x] 1.6 新增 `FileRepository` 端口：按 ID、按逻辑盘、按文件 ID 集合查询和保存

## 2. BURN/MIGRATE 状态来源扩展

- [x] 2.1 扩展 `MigrateSpec`：增加可空 `logicalDiscId`，保留旧构造器，`assign` 时保留该字段
- [x] 2.2 扩展 `CreateTaskCommand`、`TaskResourceResolver.copy`、`TaskFactory`、`TaskConverter`，透传 MIGRATE 的 `logicalDiscId`
- [x] 2.3 扩展 `MigrateTaskCreatedEvent`，增加可空 `logicalDiscId`

## 3. CLEAN 任务类型

- [x] 3.1 `TaskType` 增加 `CLEAN`
- [x] 3.2 新增 `CleanSpec`（含 `List<FileId>`）
- [x] 3.3 `TaskFactory` 增加 `createClean` 方法及 `CleanTaskCreatedEvent`
- [x] 3.4 新增 `CleanTaskCreationStrategy`，注册到 `TaskCreationStrategyRegistry`
- [x] 3.5 新增 `ObjectStorage` 端口（删除文件），默认桩实现
- [x] 3.6 新增 `CleanTaskExecutor`，调用 `ObjectStorage` 并在成功后完成任务
- [x] 3.7 新增 CLEAN typed request DTO 与 `TaskController` 端点

## 4. 文件归档状态策略

- [x] 4.1 新增 `FileArchiveStatePolicy`，订阅 `TaskCompletedEvent`
- [x] 4.2 BURN 成功时按 `BurnSpec.logicalDiscId` 将该逻辑盘文件 `markArchived`
- [x] 4.3 MIGRATE 成功时按 `MigrateSpec.logicalDiscId` 将文件 `markOnlineRestored`
- [x] 4.4 CLEAN 成功时按 `CleanSpec.fileIds` 对文件 `markOnlineRemoved`
- [x] 4.5 清理前校验目标文件 `archived=true`，否则失败，避免 `false,false`
- [x] 4.6 保证任务失败/取消/重复完成事件不改变文件状态

## 5. 持久化与查询

- [x] 5.1 新增 Flyway 迁移，给 `logical_disc_file` 增加 `online`、`archived` 并回填历史数据
- [x] 5.2 扩展 `LogicalDiscFilePO`（或新增 `FilePO`）与 Mapper/Converter
- [x] 5.3 实现 `FileRepository`
- [x] 5.4 新增文件状态只读查询服务与 `FileStatusQueryController`

## 6. 配置与验证

- [x] 6.1 确认 `CLEAN` 任务进入统一调度且不新增同步控制端点
- [x] 6.2 执行 `.\mvnw.cmd -pl device-job-app -am -DskipTests compile`
- [x] 6.3 执行 `openspec validate add-file-archive-state`
- [x] 6.4 当前阶段不新增、不修改、不运行测试；后续用户明确授权后再补文件状态与 CLEAN 测试
