# Design

## Context

动机见 `proposal.md`，行为契约见 `specs/logical-disc-allocation/spec.md`。当前 `LogicalDiscAllocationServiceImpl` 按剩余容量重排候选盘，再委托策略和求解器生成装箱计划；`LogicalDisc.addFile` 仅在占用恰好达到容量时自动封盘。

`IngestLogicalDiscFileUseCaseImpl` 已在单个事务内锁定策略、执行文件幂等检查、加载并锁定该策略的 OPEN 盘、保存结果并在提交后发布事件。`LogicalDiscRepositoryImpl.findOpenForUpdate` 已按 ID 升序查询。`LogicalDiscAllocation.changedDiscs()` 当前直接返回 `usedDiscs`，无法表达“没有接收本文件块但被封盘”的旧盘。

`LogicalDiscBurnCoordinator` 已按策略消费封盘事件，并在自动模式下对 SEALED 盘重试选盘、选光驱与创建任务；硬件任务通过 `CreateTaskUseCase` 和 `TaskScheduler` 执行。

## Goals / Non-Goals

**Goals:**

- 用一次按序遍历完成分配，候选盘只向前移动，使同一输入和盘状态产生确定结果。
- 保留领域容量规则、事务锁、提交后事件和跨盘归档约束。
- 消除仅封盘变更遗漏，确保真实使用空间和不可继续使用的尾部空间含义清晰。

**Non-Goals:**

- 不引入 FULL 等新状态、不伪造 usedBytes、不拆分或重排块，不追求最少跨盘或最优利用率。
- 不新增当前盘指针表、不改造任务调度，不让入盘事务等待硬件执行。
- 不重排并发请求的外部到达时间；同一策略以取得策略行锁后的串行处理顺序为准。
- 不搬迁历史块、不修改现有文件幂等内容比较语义、不自动归档其他 OpenSpec 变更。

## Decisions

### 1. 直接在分配领域服务实现 Next Fit

取消整文件快速路径及大小文件分流，以 `LogicalDiscAllocationService` 作为业务边界，服务内直接执行顺序分配，不保留只有单一实现的求解器抽象。先校验完整输入、对齐容量和新盘容量；任何块超过新盘容量时先抛 `AllocationCapacityException`，避免先封盘再发现无盘可放。

对策略下锁定的 OPEN 盘按 ID 升序排列，取首张作为当前盘，按输入顺序处理每一块：

1. 没有当前盘时，取下一张已有 OPEN 盘；无剩余候选时调用 context 创建新盘。
2. 当前盘放不下该块时，先结算本文件已分配到该盘的块，再调用 `seal()`；记录该盘为已变更，切换下一张盘并重试同一块。
3. 放得下时，从当前真实占用加本次累计占用的位置分配 `BlockLocation`，累计该文件在该盘的原始字节及对齐占用。
4. 恰好写满时结算并封盘；还有待分配块时才取得下一张盘。
5. 文件结束时结算当前盘的本文件分配，非满盘保持 OPEN。

每张盘对同一文件仅调用一次 `addFile`，避免逐块调用造成 fileCount 虚增。因首块放不下而仅封盘的盘不调用 `addFile`。容量不足形成的尾部空间保留在 remainingBytes 中，但 SEALED 状态禁止后续写入。预校验后遍历成本为 O(blocks + visited discs)，候选 ID 排序至多 O(discs log discs)。

备选：First Fit/Best Fit 会回头寻找可用空间，保留 solver 则仍支持绕过当前盘的路径；均不符合已确认的业务顺序。

### 2. 用盘 ID 顺序恢复当前盘，不增加持久化指针

每次入盘继续使用最小 ID 的 OPEN 盘，已有多 OPEN 盘作为有序队列逐张消费。数据库查询和领域侧都保证同一顺序，不再按剩余容量排序。现有策略行锁使同策略并发入盘互斥；保留所有 OPEN 盘的锁定方式。

新盘只在确有待分配块且现有盘全部耗尽时创建。升级后无需批量封盘或修改旧映射；旧 OPEN 盘在后续遇到无法容纳的块时自然封盘。备选持久化 currentDiscId 会引入同步和迁移成本，当前已有排序与锁足以确定当前盘。

### 3. 分别表达承载盘与变更盘

调整 `LogicalDiscAllocation` 显式包含去重、有序的 `usedDiscs`、`changedDiscs` 和原顺序 `blocks`。`usedDiscs` 仅包含本文件实际承载盘；`changedDiscs` 包含容量变更盘以及仅封盘的旧盘。按盘 ID 去重，保持首次访问顺序；不让同一盘重复保存或重复提取事件。

`crossDisc()` 继续从实际块位置计算，不能从 changedDiscs 数量推断。同步更新所有构造点与调用点；入盘用例保存全部 changedDiscs，再保存文件和块及冗余跨盘索引，最后收集这些盘的事件。

备选继续让 changedDiscs 等于 usedDiscs 会漏保存封盘，反向把仅封盘盘放进 usedDiscs 则污染文件承载语义。

### 4. 沿用封盘事件与刻录策略

继续调用幂等的 `LogicalDisc.seal()` 发布 `LogicalDiscSealedEvent`，不新增满盘状态或事件。更新注释中“仅容量写满”的描述，使因下一块放不下而结束接收也属于封盘。

事件在整个文件的入盘事务提交后发布。自动模式沿用 `LogicalDiscBurnCoordinator`，即使 usedBytes 小于 capacityBytes 也触发；手动和定时模式沿用现有门控。无硬件资源时保持 SEALED，由巡检重试；同设备刻录仍由调度器串行处理。这里的“立即触发”指做出并提交封盘决定后进入编排，不在事务内调用硬件，也不等待前盘完成后才分配后盘。

### 5. 删除旧优化路径及配置

实施时检索实际引用，移除仅用于旧方案的 allocation strategy、threshold、packing solver、plan、candidate、capacity 和 score 类型及其实现、构造器与 bean 装配。保留仍有业务意义的容量异常、allocation context 和分配结果类型。删除 `device-job.logical-disc.small-file-threshold-bytes` 与 `LOGICAL_DISC_SMALL_FILE_THRESHOLD_BYTES` 配置说明，更新 `AGENTS.md`。

旧优化行为与新规则冲突，不能作为开关保留；本变更也取代未实施 `multi-objective-logical-disc-allocation` 的算法方向，但不擅自修改该变更的产物。

## Risks / Trade-offs

- [尾部空间浪费和刻录盘数量增加] → 这是确认的业务取舍，记录真实 usedBytes，验收“不回填”行为。
- [封盘盘未承载本次文件而被遗漏] → 独立 changedDiscs，并验收旧盘 5 GiB、首块 6 GiB 的场景。
- [fileCount 按块累计或跨盘标志误判] → 每文件每盘结算一次，crossDisc 仅根据块位置计算。
- [容量异常导致封盘或块地址部分变更] → 变更前检查所有块的新盘容量可容纳性，数据库写入仍使用现有事务整体回滚。
- [重复事件或资源不可用] → 复用幂等 seal、稳定刻录 requestId 和 SEALED 巡检重试，不新建第二条调度路径。
- [历史候选盘容量可能小于下一块] → 仍按顺序封盘并切换；所有块先通过新盘容量预校验，避免因超大块无限创建盘。
- [旧测试仍引用将删除类型] → 实施前检索引用并报告；遵守仓库约定，只有用户明确授权测试工作时才修改或运行测试。

## Migration Plan

1. 实施领域分配和结果模型调整，保留现有仓储事务及 ID 升序查询。
2. 清除旧优化类和配置引用，更新装配、注释与代理指引；无数据库迁移。
3. 设置本机 JDK 17，执行 `./mvnw.cmd -pl device-job-app -am -DskipTests clean compile`，删除类后必须 clean，避免残留字节码装配。
4. 按规范场景审查顺序切盘、尾部封盘、仅封盘持久化、对齐边界、精确写满、跨盘归档及失败回滚。测试修改和执行仅在用户明确要求时开展。
5. 部署后新请求采用顺序规则，保留全部历史块位置与 OPEN 盘。回滚代码可保留已写入数据和 SEALED 状态，不重新开放已封盘盘；不得通过回滚重排历史数据。
