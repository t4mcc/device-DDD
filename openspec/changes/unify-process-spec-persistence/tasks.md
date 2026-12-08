## 1. 流程规格编解码

- [ ] 1.1 新增 `ProcessSpecVO`：`type` + `params` 键值
- [ ] 1.2 新增 `ProcessSpecCodec.encode(ProcessSpec)`，覆盖 Burn/Scan/Move/Fetch/Flip
- [ ] 1.3 新增 `ProcessSpecCodec.decode(String, ProcessType)`，按流程类型穷举还原
- [ ] 1.4 新增 `ProcessSpecCodec.toView(String, String)`，转换为 `ProcessSpecVO`
- [ ] 1.5 保留 `MoveProcessSpec` 的源/目标位置可空语义
- [ ] 1.6 为 5 种流程规格增加 JSON 往返测试

## 2. 流程持久化

- [ ] 2.1 `ProcessPO` 继承 `BasePO`，新增 `spec`，删除 `discId`、`driveId`、`logicalDiscId`、`deviceId`、`sourceLocation`、`targetLocation`、`side` 及重复的 `createTime`/`updateTime`
- [ ] 2.2 `ProcessConverter.toPO` 只映射基础字段并编码 `spec`
- [ ] 2.3 `ProcessConverter.toDomain` 按 `processType` 解码 `spec`
- [ ] 2.4 删除 `ProcessConverter` 中逐类型资源列映射方法
- [ ] 2.5 新增 V79 迁移：将 `process_record` 表重命名为 `process`
- [ ] 2.6 新增 V80 迁移：为 `process` 增加 `spec` JSON 列
- [ ] 2.7 在 V80 中按 `process_type` 从旧列回填 `spec`
- [ ] 2.8 回填后校验 `process_type` 已知但 `spec` 为空的记录
- [ ] 2.9 新增 V81 迁移：删除旧资源/位置列
- [ ] 2.10 新增 V82 迁移：为 `process` 增加 `create_by`、`update_by`、`del_flag` 审计字段
- [ ] 2.11 确认 `process` 表最终只保留核心字段与 `spec`

## 3. 流程查询

- [ ] 3.1 `ProcessVO` 删除 `discId`、`driveId`、`logicalDiscId`、`deviceId`，新增 `ProcessSpecVO spec`
- [ ] 3.2 `ProcessQueryService.toVO` 使用 `ProcessSpecCodec.toView`
- [ ] 3.3 按任务查询、按类型存在性判断保持现有查询条件与排序
- [ ] 3.4 空 `spec` 返回空参数视图，不影响任务详情

## 4. 前端流程展示

- [ ] 4.1 `TaskProcessVO` 删除资源字段，新增 `spec: ProcessSpecVO`
- [ ] 4.2 任务列表展开的流程表列改为流程ID、类型、状态、流程参数
- [ ] 4.3 实现按 `spec.type` 生成流程参数摘要
- [ ] 4.4 任务详情弹窗的流程表展示流程参数，空参数显示“无流程参数”
- [ ] 4.5 删除任务页对流程级 `discId`/`driveId`/`deviceId` 的展示引用

## 5. 验证

- [ ] 5.1 运行 `.\mvnw.cmd -pl device-job-app -am -DskipTests clean compile`
- [ ] 5.2 运行流程规格编解码、`ProcessConverter`、`ProcessQueryService` 测试
- [ ] 5.3 在开发库执行 V79/V80/V81，检查各流程类型 `spec` 内容正确
- [ ] 5.4 验证流程查询不再返回流程级资源字段
- [ ] 5.5 运行任务相关前端文件的类型检查与 ESLint
- [ ] 5.6 启动后端，检查任务展开流程参数与详情流程表
- [ ] 5.7 运行 `openspec.cmd validate unify-process-spec-persistence --strict`
