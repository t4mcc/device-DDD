# Proposal

## Why

领域层目前混用 `IllegalArgumentException` 和 `IllegalStateException`：参数缺失、非法 ID、状态迁移违规、容量不足等错误没有统一语义。调用方无法稳定区分“调用参数有问题”和“业务规则不允许”，重构时也容易把领域层所有异常机械替换成 `DomainException`，反而丢失错误分类。

需要把异常语义固化为项目规则，并只在真正表达业务规则违反的地方引入 `DomainException`。

## What Changes

- 明确异常分类规则：
  - **参数错误**使用 `IllegalArgumentException`：空值、空白字符串、非法 ID、非正数、格式错误、缺少必填字段、非法枚举值等。
  - **业务规则违反**使用 `DomainException`：状态迁移非法、资源冲突、容量不足、配置已冻结、跨聚合业务约束不满足等。
- 新增 `org.dxy.domain.exception.DomainException`，作为领域业务规则异常的基类（非受检异常）。
- `IllegalStateException` 仅保留给技术/编程错误；凡表达领域状态或业务规则的 `IllegalStateException` 改为 `DomainException`。
- 保留已有具体业务异常，并让它们继承 `DomainException`，例如 `DiscSerialNumberConflictException`。
- 不进行机械替换：逐处判断异常语义，参数校验仍使用 `IllegalArgumentException`。
- 在 `AGENTS.md` 写入异常约定，作为后续开发规则。
- 现有 HTTP 接口的返回结构保持不变；异常类型变化属于内部契约调整。**BREAKING**：捕获 `IllegalStateException` 判断业务错误的调用方需要改为捕获 `DomainException`。

## Capabilities

### New Capabilities

- `domain-error-conventions`: 领域异常分类、`DomainException` 使用边界、具体业务异常继承规则，以及禁止机械替换的约束。

### Modified Capabilities

<!-- openspec/specs/ 当前为空；本次新增能力，无既有主规格需要修改。 -->

## Impact

- `device-job-domain`：新增 `DomainException`；调整聚合、实体、领域服务和值对象中业务规则异常的抛出类型；具体异常继承关系调整。
- `device-job-case`：应用层仍可在命令校验阶段使用 `IllegalArgumentException`；需要区分业务异常的捕获逻辑改为识别 `DomainException`。
- `device-job-trigger`：现有 `@ExceptionHandler(Exception.class)` 保持兼容，无需改变返回结构。
- `AGENTS.md`：新增异常分类与使用边界规则。
- 不修改测试；不改变数据库结构；不改变接口路径和响应模型。
