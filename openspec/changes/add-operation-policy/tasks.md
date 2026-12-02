## 1. 领域模型

- [ ] 1.1 新增 `PolicyId` 值对象
- [ ] 1.2 新增 `BurnMode`、`CleanMode`、`MigrateMode` 值对象/枚举；光盘类型复用现有 `DiscModel`
- [ ] 1.3 新增 `OperationPolicy` 聚合，持有 `policyId`、`name`、`burnMode`、`cleanMode`、`migrateMode`、`discModel`、`enabled`
- [ ] 1.4 在聚合内实现 `enable`/`disable`、`update` 与模式取值校验
- [ ] 1.5 新增 `OperationPolicyRepository` 端口：`findActive`、按 ID 查询、列表、保存

## 2. 持久化

- [ ] 2.1 新增 Flyway 迁移：`operation_policy` 表（`disc_model` 复用 `DiscModel`）
- [ ] 2.2 新增 `OperationPolicyPO`、Mapper、Converter
- [ ] 2.3 实现 `OperationPolicyRepository`

## 3. 策略决策与触发接入

- [ ] 3.1 新增 `OperationPolicyDecider`，统一读取启用策略并输出是否/如何触发
- [ ] 3.2 `LogicalDiscBurnCoordinator` 满盘时按 `burnMode` 门控，仅 `FULL_DISC` 创建 BURN
- [ ] 3.3 选盘时按策略 `discModel` 过滤候选物理盘（`Disc.model`）
- [ ] 3.4 新增定时刻录巡检，`burnMode=SCHEDULED` 时创建 BURN
- [ ] 3.5 新增刻录后清理触发，`cleanMode=AFTER_BURN` 且 BURN 成功后创建 CLEAN
- [ ] 3.6 新增定时清理巡检，`cleanMode=SCHEDULED` 时创建 CLEAN
- [ ] 3.7 新增定时回迁巡检，`migrateMode=SCHEDULED` 时创建 MIGRATE
- [ ] 3.8 保证无启用策略或 `MANUAL` 模式不自动触发

## 4. 查询与更新接口

- [ ] 4.1 新增策略创建/更新/启用停用用例
- [ ] 4.2 新增 `PolicyQueryController`：列表、详情、创建、更新端点

## 5. 验证

- [ ] 5.1 执行 `.\mvnw.cmd -pl device-job-app -am -DskipTests compile`
- [ ] 5.2 执行 `openspec validate add-operation-policy`
- [ ] 5.3 当前阶段不新增、不修改、不运行测试；后续用户明确授权后再补策略决策测试
