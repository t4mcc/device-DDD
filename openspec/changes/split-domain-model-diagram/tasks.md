## 1. 准备与元素盘点

- [x] 1.1 盘点 `docs/设备建模图.puml` 全部元素，产出归属清单（领域 / 应用 / 读模型），确保零遗漏
- [x] 1.2 确认 `docs/lib_eventstorming.puml` 宏清单（Person/System/Command/DomainEvent/Aggregate/Policy/Service/Saga/ReadModel/Query）可被三图复用
- [x] 1.3 在 `docs/` 下确定命名约定与相对 `!include` 路径

## 2. 领域模型图

- [ ] 2.1 创建 `docs/领域模型图.puml`，头部 `!include lib_eventstorming.puml` 并设置 theme/title
- [ ] 2.2 迁移 6 个聚合（Device、RobotArm、Magazine、Drive、Disc、Task）及其状态字段/值对象
- [ ] 2.3 迁移全部领域事件（Domain Events），保持聚合→事件的“单一发布者”关系
- [ ] 2.4 迁移领域不变量 note（单盘限制、列对准、软件互斥、抽片/盘匣前置、原位分离、槽位唯一）
- [ ] 2.5 校验：图中不含 Saga/Policy/TaskDispatcher/AlarmService/任何读模型投影

## 3. 应用编排图

- [ ] 3.1 创建 `docs/应用编排图.puml`，复用样式库
- [ ] 3.2 迁移 TaskDispatcher 与 4 个 Task Saga（Burn/Scan/Migrate/Move）
- [ ] 3.3 迁移 5 个 Policy（ExplicitResource/ResourceDiscovery/HardwareFact/StateSync/Compensation）与 AlarmService
- [ ] 3.4 迁移“消费事件 → 下发命令”关系；领域事件按名引用，不重定义事件字段/归属
- [ ] 3.5 校验：图中不重定义任何聚合状态字段

## 4. 读模型图

- [ ] 4.1 创建 `docs/读模型图.puml`，复用样式库
- [ ] 4.2 迁移六本台账（TaskStatusView、DriveLedgerView、DrumView、RobotArmView、MagazineView、DiscLocationView）+ AlarmView
- [ ] 4.3 迁移各投影的来源事件关系
- [ ] 4.4 校验：图中不含命令、Saga 编排或聚合状态定义

## 5. 总览入口

- [ ] 5.1 创建 `docs/设备建模总览.puml`（或 docs 索引），用一句话说明每层职责
- [ ] 5.2 总览引用/链接领域、编排、读模型三张图（仅引用，不复制元素）

## 6. 验证与收尾

- [ ] 6.1 渲染校验：三图 + 总览均无 PlantUML 语法错误
- [ ] 6.2 元素核对：原图清单 ↔ 三图，确认零遗漏、零重复
- [ ] 6.3 确认三图均通过单一 `!include` 复用样式库，无宏重复定义
- [ ] 6.4 将 `docs/设备建模图.puml` 移入 `docs/archive/`（或删除），消除双事实来源
- [ ] 6.5 运行 `openspec validate split-domain-model-diagram` 通过
