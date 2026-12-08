## 1. 规格编解码

- [x] 1.1 新增 `TaskSpecVO`：`type` + `params` 键值
- [x] 1.2 新增 `TaskSpecCodec.encode(TaskSpec)`，覆盖 17 种任务规格并输出扁平 JSON
- [x] 1.3 新增 `TaskSpecCodec.decode(String, TaskType)`，按类型穷举还原规格
- [x] 1.4 新增 `TaskSpecCodec.toView(String, String)`，转换为 `TaskSpecVO`
- [x] 1.5 支持 `CLEAN` 的 `fileIds` 数组与旧逗号字符串两种格式
- [x] 1.6 为全部规格增加 JSON 往返测试，重点覆盖 `BURN`、`PLACE_DISC`、`MOVE_ROBOT_ARM`、`CLEAN`

## 2. 任务持久化

- [x] 2.1 `TaskPO` 新增 `spec`，删除 `magazineId`、`discId`、`driveId`、`deviceId`、`target*`、`logicalDiscId`、`fileIds`、`migrateReturnMode`
- [x] 2.2 改造 `TaskConverter.toPO`：只映射基础字段并编码 `spec`
- [x] 2.3 改造 `TaskConverter.toDomain`：按 `taskType` 解码 `spec`
- [x] 2.4 删除 `TaskConverter` 中所有逐类型资源列映射方法
- [x] 2.5 新增 V77 迁移：为 `task` 增加 `spec` JSON 列
- [x] 2.6 在 V77 中按 `task_type` 从旧列回填 `spec`，覆盖全部 17 种类型
- [x] 2.7 回填后校验 `task_type` 已知但 `spec` 为空的记录
- [x] 2.8 新增 V78 迁移：删除旧资源/设备列
- [x] 2.9 确认 `task` 表最终只保留基础字段与 `spec`

## 3. 任务查询

- [x] 3.1 `TaskVO` 删除 `deviceId`、`discId`、`driveId`、`magazineId`、`logicalDiscId`、`fileIds`，新增 `TaskSpecVO spec`
- [x] 3.2 `TaskQueryService.toVO` 使用 `TaskSpecCodec.toView`
- [x] 3.3 任务列表、汇总、详情接口保持路径与分页结构不变
- [x] 3.4 空 `spec` 或未知 `spec` 返回空参数视图，不影响列表/详情

## 4. 前端任务页

- [x] 4.1 更新 `TaskVO` 类型：删除资源字段，新增 `spec: TaskSpecVO`
- [x] 4.2 任务列表列改为任务编码、类型、状态、任务参数、创建时间、操作
- [x] 4.3 实现按 `spec.type` 生成参数摘要
- [x] 4.4 详情弹窗展示 `spec.type` 与参数键值表，空参数显示“无任务参数”
- [x] 4.5 流程记录表继续展示 process 的光盘/光驱/设备，不从任务 spec 推导
- [x] 4.6 删除任务页对 `deviceId`、`discId`、`driveId` 的展示引用

## 5. 验证

- [x] 5.1 运行 `.\mvnw.cmd -pl device-job-app -am -DskipTests clean compile`
- [x] 5.2 运行规格编解码、`TaskConverter`、`TaskQueryService` 测试
- [x] 5.3 在开发库执行 V77 回填，检查各任务类型 `spec` 内容正确
- [x] 5.4 验证任务列表与详情不再返回任务级资源字段
- [x] 5.5 运行任务相关前端文件的类型检查与 ESLint
- [x] 5.6 启动后端，手工检查任务列表、任务参数详情与流程记录
- [x] 5.7 运行 `openspec.cmd validate unify-task-spec-persistence --strict`
