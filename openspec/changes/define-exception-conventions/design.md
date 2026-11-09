# Design

## Context

参见 `proposal.md`。当前领域层没有统一的业务异常类型，`IllegalArgumentException` 和 `IllegalStateException` 同时承担参数校验和业务规则判断。现有具体异常 `DiscSerialNumberConflictException` 直接继承 `RuntimeException`，尚未纳入统一体系。

本次只调整异常语义和项目规则，不改变领域模型、接口路径、响应结构或数据库。

## Goals / Non-Goals

**Goals:**

- 新增 `DomainException` 作为业务规则异常基类。
- 给出可执行的异常分类判断标准，而不是依赖异常名称。
- 审计现有领域代码，只把明确的业务规则违反改为 `DomainException`。
- 把规则写入 `AGENTS.md`，约束后续开发。

**Non-Goals:**

- 不把所有 `IllegalArgumentException` 或 `IllegalStateException` 批量替换。
- 不引入异常错误码体系、国际化或统一错误响应重构。
- 不修改测试。
- 不改变任何业务行为、状态机或接口契约。

## Decisions

### 1. `DomainException` 放在领域模块

```text
org.dxy.domain.exception.DomainException extends RuntimeException
```

提供：

```java
public DomainException(String message)
public DomainException(String message, Throwable cause)
```

理由：

- 领域层不依赖 Spring，异常也必须保持框架无关。
- 非受检异常，避免污染所有方法签名。
- 与现有 `DiscSerialNumberConflictException` 同包，便于统一。

替代方案：每个业务规则一个异常类。否决原因是当前异常数量会快速膨胀，且调用方主要关心“业务拒绝”而不是具体子类。

### 2. 分类标准：看“谁错了”，不看异常名称

| 场景 | 异常 | 判断依据 |
|---|---|---|
| 必填参数为空、空白、格式错误 | `IllegalArgumentException` | 调用方传参不合法 |
| 非法 ID、非法枚举、非正数、越界列号 | `IllegalArgumentException` | 输入值本身不合法 |
| 聚合/值对象构造缺少必填字段 | `IllegalArgumentException` | 构造参数不完整 |
| 状态迁移不允许 | `DomainException` | 对象当前状态违反业务规则 |
| 容量、库存、剩余空间不足 | `DomainException` | 业务约束不满足 |
| 配置已冻结、不可修改 | `DomainException` | 业务生命周期规则 |
| 唯一性/绑定冲突 | `DomainException` | 跨聚合业务约束 |
| 资源不可用、不在库、未登记型号 | `DomainException` | 资源业务状态不允许 |
| 技术错误、不可能分支 | `IllegalStateException` | 编程错误，不是业务拒绝 |

关键区别：

```text
参数错误：即使业务数据完全正常，这个调用也不该被发起
业务错误：参数本身合法，但当前业务状态不允许
```

### 3. 逐处审计，不做全局替换

审计顺序：

1. 聚合根：`Task`、`Disc`、`LogicalDisc`、`File`、`OperationStrategy`、`Device`。
2. 实体：`RobotArm`、`Drum`、`FileBlock`。
3. 领域服务：`DiscMoveDomainServiceImpl`、`StrategyMagazineServiceImpl`、逻辑盘分配服务。
4. 应用层业务校验：策略冻结、桶已绑定策略、设备未激活等。

每处必须回答：

```text
这是参数不合法，还是业务规则不允许？
```

只有后者才改为 `DomainException`。

明确保留为 `IllegalArgumentException` 的典型例子：

- `LogicalDisc` 的文件大小必须大于 0。
- `DiscPosition` 的列号必须从 1 开始。
- `BurnSpec` 缺少光盘 ID 或光驱 ID。
- `OperationStrategy` 缺少设备、型号或盘匣集合为空。

明确改为 `DomainException` 的典型例子：

- `LogicalDisc.addFile`：逻辑盘不在接收文件状态、剩余容量不足。
- `LogicalDisc.markBurning`：只有 `FULL` 逻辑盘可以创建刻录任务。
- `Task.cancel`：当前状态不允许取消。
- `Disc`：未登记型号、不可用、不在库、容量不足。
- `RobotArm`：机械手不空闲、未携带光盘或携带光盘时归位。
- `Drum`：转筒未锁定时移动机械手。
- `OperationStrategyUseCaseImpl`：桶已绑定策略、策略已产生逻辑盘后修改配置。
- `CreateTaskUseCaseImpl`：设备未激活。

### 4. 保留具体业务异常

`DiscSerialNumberConflictException` 改为继承 `DomainException`，保留类名和构造器。调用方仍可精确捕获该异常，也可以统一捕获 `DomainException`。

应用层 `LogicalDiscValidationException` 继续表示 MQ 文件消息校验失败，不强制纳入 `DomainException`；它属于输入契约校验，不是领域业务规则。

### 5. 应用层不重复包装异常

- 领域抛出的 `DomainException` 直接向上传播。
- 应用层不把 `DomainException` 再包装成 `IllegalArgumentException`。
- 应用层自己的命令参数校验继续使用 `IllegalArgumentException`。
- 接口层保持现有 `@ExceptionHandler(Exception.class)` 和 `R.fail(message)`，不改变响应结构。

### 6. 文档固化

在 `AGENTS.md` 的编码约定中增加：

- 参数错误 → `IllegalArgumentException`
- 业务规则违反 → `DomainException`
- 技术/编程错误 → `IllegalStateException`
- 禁止机械替换
- 新增具体业务异常时继承 `DomainException`

## Risks / Trade-offs

- [调用方捕获 `IllegalStateException` 判断业务错误] → 本次属于内部契约调整；应用层和接口层统一改为捕获 `DomainException`，文档标注 **BREAKING**。
- [审计时误把参数错误改成业务异常] → 使用“参数本身是否合法”判断标准，并在任务中逐项列出保留/转换示例。
- [异常类型变化影响测试断言] → 本次不修改、不运行测试；后续测试调整单独处理。
- [只改部分代码导致风格不一致] → 任务覆盖领域聚合、实体、领域服务和应用层业务校验；剩余参数校验保持原样是有意为之。
- [新增异常基类被滥用] → 文档明确禁止机械替换，评审时检查异常语义。

## Migration Plan

1. 新增 `DomainException`。
2. 调整 `DiscSerialNumberConflictException` 继承关系。
3. 按聚合/服务逐项审计并调整业务规则异常。
4. 更新 `AGENTS.md`。
5. 执行 `.\mvnw.cmd -pl device-job-app -am -DskipTests clean compile`。
6. 回滚：异常类型变更不涉及数据，回滚代码即可。
