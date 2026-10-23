## 1. 审计现有设备调用

- [x] 1.1 列出手动设备用例中的 `DeviceExecution` 调用，确认每个只涉及单聚合
- [x] 1.2 列出 MOVE/BURN/SCAN/MIGRATE actions 中的 `DeviceExecution` 调用，区分原子步骤与跨聚合步骤
- [x] 1.3 检查 `DiscMoveService` 是否只协调跨聚合规则，且不访问 Repository/EventBus/事务
- [x] 1.4 标记明确越界项（应用层跨聚合规则、领域服务访问仓储/事件/事务）

## 2. 修正越界

- [x] 2.1 对单聚合原子动作，保持“端口成功 → 聚合方法”，不新增领域服务
- [x] 2.2 将应用中发现的跨聚合规则收敛到领域服务（如移盘/还盘）
- [x] 2.3 将领域服务中发现的 Repository/EventBus/事务依赖移回应用层
- [x] 2.4 不引入 `DeviceOperationService` 或类似的通用原子设备服务

## 3. 文档与图示

- [x] 3.1 在 `AGENTS.md` 固化三条执行粒度原则与调用顺序
- [x] 3.2 更新 `docs/应用编排图.puml`：标注应用层编排、领域服务、原子动作
- [x] 3.3 更新 `docs/领域模型图.puml`：标注 `DiscMoveService` 为跨聚合领域服务

## 4. 验证

- [x] 4.1 运行 `.\mvnw.cmd -pl device-job-app -am clean test`，确认行为不变
- [x] 4.2 全局搜索确认不存在通用原子设备服务
- [x] 4.3 记录审计结论：哪些调用保留、哪些收敛、哪些无需改动
