# Tasks

> 按 `AGENTS.md`：当前阶段不新增、不运行、不修改测试。异常调整逐处判断语义，禁止全局替换。验证以编译、代码审查和 `openspec validate` 为主。

## 1. 异常基础设施

- [x] 1.1 新增 `org.dxy.domain.exception.DomainException`（继承 `RuntimeException`，提供 message 和 cause 构造器），编译通过
- [x] 1.2 将 `DiscSerialNumberConflictException` 改为继承 `DomainException`，保留现有类名和构造器，编译通过

## 2. 聚合与实体审计

- [x] 2.1 审计 `LogicalDisc`：状态和容量规则改为 `DomainException`，文件大小/分配空间等参数校验保留 `IllegalArgumentException`，编译通过
- [x] 2.2 审计 `Task`：取消状态等业务规则改为 `DomainException`，任务 ID 等参数校验保持不变，编译通过
- [x] 2.3 审计 `Disc`：未登记型号、不可用、不在库、容量不足等业务规则改为 `DomainException`；序列号为空、容量参数非法保留 `IllegalArgumentException`，编译通过
- [x] 2.4 审计 `File`：归档状态和清理前置条件改为 `DomainException`；文件 ID、大小、路径等构造参数保留 `IllegalArgumentException`，编译通过
- [x] 2.5 审计 `Device`、`RobotArm`、`Drum`、`FileBlock`：业务状态检查改为 `DomainException`；尺寸、坐标、块大小等参数检查保留 `IllegalArgumentException`，编译通过
- [x] 2.6 审计 `OperationStrategy`、`Bucket`：构造期必填字段和盘匣非空继续使用 `IllegalArgumentException`，确认没有需要转换的业务状态异常，编译通过

## 3. 领域服务与应用层规则

- [x] 3.1 `StrategyMagazineService`：策略与盘匣跨设备绑定改为 `DomainException`，空参数检查保留 `IllegalArgumentException`，编译通过
- [x] 3.2 审计 `DiscMoveDomainServiceImpl`：逐处区分移动前置条件、硬件失败和参数错误；只把业务规则违反改为 `DomainException`，不替换 `MoveStepException`，编译通过
- [x] 3.3 `OperationStrategyUseCaseImpl`：桶已绑定策略、策略已产生逻辑盘后修改配置改为 `DomainException`；缺少 ID、桶/设备不存在等参数错误保留 `IllegalArgumentException`，编译通过
- [x] 3.4 `CreateTaskUseCaseImpl`：设备未激活改为 `DomainException`；任务类型为空、缺少宿主设备等参数错误保持 `IllegalArgumentException`，编译通过
- [x] 3.5 检查 MQ 入盘用例：`LogicalDiscValidationException` 继续表示文件消息契约校验，不纳入 `DomainException`；确认没有业务规则被误标为参数错误，编译通过

## 4. 项目规则

- [x] 4.1 在 `AGENTS.md` 增加异常约定：参数错误 → `IllegalArgumentException`，业务规则违反 → `DomainException`，技术/编程错误 → `IllegalStateException`，并附保留/转换示例
- [x] 4.2 在 `AGENTS.md` 明确禁止机械替换领域异常，新增具体业务异常必须继承 `DomainException`，人工核对文档内容

## 5. 验证

- [x] 5.1 全局检查领域模块剩余 `IllegalStateException`，逐条确认只表达技术/编程错误；记录仍保留的 `IllegalArgumentException` 均属于参数校验
- [x] 5.2 执行 `.\mvnw.cmd -pl device-job-app -am -DskipTests clean compile` 通过
- [x] 5.3 执行 `openspec validate define-exception-conventions --strict` 通过

## Workflow follow-up

- 在评审通过后归档本 change。
- 归档后确认 `AGENTS.md` 的异常规则保留在主项目文档中。
