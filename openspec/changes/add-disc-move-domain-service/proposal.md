## Why

盘匣弹出、机械手取盘、盘匣关闭、光驱弹出、机械手放盘、光驱关闭是设备的原子能力，但当前“移盘”的组合顺序分散在应用层动作类中，领域层只有 `DiscMoveService` 规划、没有真正表达一次移盘的领域服务。新增一个专门的移盘领域服务，可以把“原子能力如何组合成一次移盘”固定在领域层，应用层只负责持久化、事件发布和流程推进。

## What Changes

- 新增 `DiscMoveService` 接口（`org.dxy.domain.service`），只接收应用层已加载的 `DiscMoveContext`：`move(DiscMoveContext context)`。
- 新增 `DiscMoveServiceImpl` 实现：按密封上下文方向直接执行步骤，旋转在执行时实时判断，失败时就地补偿。
- 移盘与还盘统一由 `move` 表达：槽位 → 光驱、槽位 → 槽位、光驱 → 槽位。
- 返回 `DiscMoveResult`：成功/失败、已完成步骤、失败步骤、产生的领域事件；实现不访问 Repository、不保存、不发布事件、不开启事务。
- 应用层 MOVE 任务直接调用该领域服务：`TaskDispatcher` → `MoveTaskHandler` → `DiscMoveService`，不再经过 `MoveProcessManager`。
- 不改变 HTTP API、领域事件、数据库或前端协议。

## Capabilities

### New Capabilities

- `disc-move-domain-service`: 领域层一次移盘的编排契约：原子能力顺序、上下文、结果、事件产出与失败语义。

### Modified Capabilities

<!-- openspec/specs/ 为空，无既有主规格需要修改。 -->

## Impact

- `device-job-domain`：新增 `DiscMoveService`、`DiscMoveServiceImpl`、`DiscMoveContext`、`DiscMoveResult`；复用 `MoveStep` 记录执行结果。
- `device-job-case`：新增 `MoveTaskHandler`，由 `TaskDispatcher` 直接调用；删除 MOVE Process Manager 及其定义/状态/动作类。
- `device-job-app`：新增 `DomainServiceConfig`，把领域服务 `DiscMoveServiceImpl` 注册为 Bean。
- 测试：新增领域服务单元测试，覆盖装盘/槽位移动、原子能力顺序、失败中止与事件产出；新增 `MoveTaskHandlerTest` 覆盖成功/失败终态。
- 文档：`AGENTS.md`、应用/领域模型图同步 MOVE 直连领域服务。
- 无 API、数据库、前端变更。
