# 字段 VIP 审计报告 — 滚筒设备事件风暴

> 判定标准：**VIP 字段 = 聚合/命令/事件中不可从其他聚合或已有事实派生的最小字段集**。
> 位置类信息全部通过 `discId` → Disc 台账（或资源台账）解析，不冗余存储。

---

## 一、聚合根字段审计（6 个聚合）

### 1. Device（滚筒设备）

| 字段 | 判定 | 为什么需要 |
|------|------|-----------|
| `deviceId` | ✅ VIP | 聚合身份。所有设备级命令（注册/旋转滚筒）与事件的归属锚点 |
| `ip` | ✅ VIP | 与 PLC/光驱控制器建立通信的连接事实，注册时下发，不可派生 |
| `port` | ✅ VIP | 同上 |
| `status` | ✅ VIP | 设备整体可用性（在线/离线），影响任务是否可派发 |
| `drumStatus` | ✅ VIP | **互锁规则2**：机械手抓/放盘前必须校验「滚筒静止锁定」。这是设备独有状态，别处没有 |
| `layout : DeviceLayout` | ✅ VIP | **几何与标定，不是光盘位置**。①空间定义：6列×15层×5盘匣×12槽，放盘时判断「坐标存不存在、合不合法」；②坐标→Z轴标定：机械手 `CarryMove(目标Z轴高度)` 的 Z 值由「层→Z」映射换算，属设备标定数据。**光盘占用位置不在 Device** —— 在 Disc.currentLocation（每张盘自己知道）+ Magazine.slots（槽位占用） |

> ❌ 已删除：`deviceType` —— 命令/事件携带但聚合不存、无任何下游消费。

### 2. RobotArm（机械手）

| 字段 | 判定 | 为什么需要 |
|------|------|-----------|
| `robotId` | ✅ VIP | 聚合标识，抓/放/移动命令的路由目标 |
| `status` | ✅ VIP | **规则1/3**：抓盘前必须校验「空闲且无携带盘」；状态机不可派生（硬件事实） |
| `carryingDiscId` | ✅ VIP | **规则1（单盘限制）+ 规则5（闭环）**：掉盘时「异常暂态」光盘的定位唯一依据。手上有哪张盘，必须显式记录，不允许推断 |
| `zPosition` | ✅ VIP | **规则2（安全互锁）**：判断机械手是否处于安全高度，滚筒才允许旋转。硬件实时状态 |

### 3. Magazine（盘匣）

| 字段 | 判定 | 为什么需要 |
|------|------|-----------|
| `magazineId` | ✅ VIP | 聚合标识 |
| `column / layer / magazineNo` | ✅ VIP | 盘匣的物理身份。虽然是设备布局的一部分，但**盘匣台账**（业务数据需求）明确要求记录位置（列、层）；且 Magazine 作为独立聚合根，没有它无法回答「这个匣子在哪」 |
| `openState` | ✅ VIP | **规则2/流程前置**：抓盘前必须「拉开盘匣」，放盘后「关闭盘匣」。开合状态是硬件事实 |
| `slots: 12槽位→光盘ID占用` | ✅ VIP | **规则6（槽位唯一）的执行点**：「这个槽位能不能放」必须在 Magazine 聚合内部一票裁决。若从 Disc 反向推导，是 O(N) 全表扫描且无法在聚合内强制不变量 |

### 4. Drive（光驱）

| 字段 | 判定 | 为什么需要 |
|------|------|-----------|
| `driveId` | ✅ VIP | 聚合标识 |
| `deviceId` | ✅ VIP | 所属设备归属（光驱是设备子资源，跨聚合引用） |
| `status` | ✅ VIP | **规则4（光驱独占）**：任务下发前校验「光驱空闲」 |
| `currentDiscId` | ✅ VIP | **规则4**：一个光驱同一时间只能容纳一张光盘。装了哪张盘必须显式记录 |
| `trayState` | ✅ VIP | **规则2（安全互锁）**：抽片必须「完全弹出」机械手才能抓/放盘 |

### 5. Disc（光盘）

| 字段 | 判定 | 为什么需要 |
|------|------|-----------|
| `discId` | ✅ VIP | 聚合标识，**一切位置信息的解析入口** |
| `discCode` | ✅ VIP | 条码/RFID 是业务文档规定的**物理资产唯一标识**，与系统内 discId 是两套标识（人扫的是条码） |
| `homeLocation` | ✅ VIP | **原位固化（登记后不变）**：currentLocation 变为「在光驱/机械手携带」时不覆盖它；归还/回迁目标由它解析，原位永不丢失（规则5）。此前依赖 currentLocation 解析原位存在致命漏洞，已修正 |
| `status` | ✅ VIP | **规则5**：在库/机械手携带/在光驱/异常暂态/出库离线/故障损坏 —— 闭环规则要求任何时刻都知道盘的物理态，「机械手携带」「异常暂态」不可由其他信息推断 |
| `currentLocation` | ✅ VIP | **规则5（位置不丢失）**：光盘台账要求「当前位置（列、层、盘匣、槽位）」，随物理事实实时更新 |

### 6. Task（任务单）

| 字段 | 判定 | 为什么需要 |
|------|------|-----------|
| `taskId` | ✅ VIP | 聚合标识，全流程关联锚点 |
| `taskType` | ✅ VIP | 决定走哪个 Saga、执行什么光驱动作（刻录/读取/扫描/移动）。**业务意图，不可派生** |
| `discId` | ✅ VIP | 工作对象。源槽位/归还原位都由它解析 —— 这是「VIP 最小化」的关键取舍 |
| `driveId` | ✅ VIP | 目标光驱。刻录/扫描/回迁的执行资源；场景A（入驱）的目标。**预留后才确定，不可派生** |
| `status` | ✅ VIP | 任务生命周期状态（执行中/成功/失败/已取消） |

> ❌ 已删除（历史轨迹）：`source/target`（笼统字段，语义不明）
> ⛔ 不存（派生）：`sourcePosition`（→ Disc.currentLocation）、`returnPosition`（归还原位 → discId 解析）
> ✅ 只保留事件/读模型携带：`业务来源`（业务意图，经 `*TaskCreated` 事件流向 TaskStatusView，聚合不存）

---

## 二、命令字段审计（原则：命令携带 = 路由ID + 不可派生的业务意图 + 硬件执行参数）

**本轮删除的可派生字段：**

| 命令 | 删除字段 | 派生路径 |
|------|----------|----------|
| `ReserveDrive` | `设备ID` | 光驱ID → Drive.deviceId |
| `PickDisc` | `来源（盘匣槽位或光驱抽片）` | discId → Disc.status 判定：在库→槽位，在光驱→抽片 |
| `StartBurn/StartScan/StartMigrate` | `设备ID`、`光盘ID` | 光驱ID → Drive.deviceId / Drive.currentDiscId |
| `ReturnDisc` | `设备ID`、`源光驱ID` | 光盘在光驱 → Disc.currentDriveId |
| `CreateMoveTask` | `移动场景A/B/C` | 目标=光驱→入光驱；源=光驱→出光驱；否则→库内移库 |
| `RegisterDevice` | `设备类型` | 无下游消费（聚合不存、事件无消费者） |

**保留的字段及理由：**

| 命令 | 字段 | 理由 |
|------|------|------|
| `CreateBurn/Scan/MigrateTask` | `业务来源`、`目标光驱ID(可空)` | 业务意图：来源不可派生；目标光驱可显式指定或走自发现策略（可空） |
| `CreateMoveTask` | `源位置`、`目标位置` | **移动目标是新槽位，无法从 discId 派生**（场景B出驱/场景C移库） |
| `FindAvailableDiscAndDrive` | `任务ID`、`设备ID` | 自发现作用域：在哪个设备里扫 |
| `RotateDrum` | `目标列` | 硬件执行参数（滚筒舵机指令），执行时即时下发 |
| `CarryMove` | `目标Z轴高度` | 硬件执行参数（层→Z映射即时代入 DeviceLayout 计算） |
| `PlaceDisc` | `目标=盘匣槽位或光驱抽片` | 移动任务的目标是业务意图；刻录流程的目标（光驱抽片）也已由任务上下文确定，保留参数使指令自包含 |
| `CancelTask` | `原因` | 业务事实，进告警/日志 |

---

## 三、事件字段审计（原则：事件是事实，可携带见证数据，但删纯冗余）

| 事件 | 判定 | 说明 |
|------|------|------|
| `DiscBound.源位置` | ✅ 保留 | Disc 发布时自知的事实，DiscLocationView 投影需要 |
| `DiscPicked/DiscPlaced.来源/目标位置` | ✅ 保留 | 机械手上报的**已发生事实**；光盘台账、盘匣槽位占用投影依赖 |
| `DiscMove*.目标Z轴高度` | ✅ 保留 | PLC 执行事实 |
| `Return*/MigrationStarted.源光驱ID/归还位置` | ✅ 保留 | 机械手执行时的已发生事实；归还最终位置是台账必需 |
| `*TaskCreated.目标光驱ID(可空)` | ✅ 保留 | 创建时的资源指定意图 |
| `DiscAndDriveAssigned.指定资源方式 / Found.设备内资源发现` | ✅ 保留 | 区分两种分配策略来源，审计用 |
| `DeviceRegistered.设备类型` | ❌ 已删 | 无人消费 |

---

## 四、读模型字段审计（对照业务五本台账）

| 读模型 | 调整 | 理由 |
|--------|------|------|
| `TaskStatusView` ✅ | 无调整（上一轮已删 retryCount/returnPosition） | 与业务「任务日志」对齐：任务ID、类型、机械手动作记录、执行结果、时间戳 |
| `DriveLedgerView` | ❌ 删除 `driveCode` | 业务台账定义：光驱ID(1-N) 即编号，再加人工编码是冗余 |
| `RobotArmView` ✅ | 无调整 | 机械手台账：状态、携带盘ID、Z轴 |
| `MagazineView` ✅ | 无调整 | 盘匣台账：位置、开合、12槽位占用 |
| `DiscLocationView` | 🔧 `locationType/locationId` → `status + currentLocation(列/层/盘匣/槽位)` | 与业务「光盘台账」对齐：当前位置+当前状态是台账必备；抽象 locationType 是多余的中介 |

---

## 五、终版补充（状态同步 + 补偿闭环，落地模型收敛）

在 VIP 审计后，对照「可落地可实现」标准补齐了三件事：

1. **Disc 拆分 homeLocation / currentLocation**：原位是登记后不变的字段；归还/回迁以 homeLocation 为准。解决「currentLocation 被覆盖后原位丢失」的硬伤。
2. **跨聚合状态同步**：新增 `StateSyncPolicy`（事件→命令桥梁）与新命令
   `UpdateDiscLocation / OccupySlot / ReleaseSlot / LoadDrive / ReleaseDrive`。
   读模型投影不更新聚合写侧状态；三处台账（Disc/Magazine/Drive）的一致性由该策略维持。
3. **补偿闭环**：新增 `CompensationPolicy` 与 `FailTask / RecoverDisc` 命令。
   `*Failed → FailTask + ReleaseDrive`；掉盘走告警 + 人工 `RecoverDisc`；取消任务释放已占资源。
   Saga 只发 `CompleteTask`，终态事件由 Task 聚合发布，TaskDispatcher 不代发。

新增的显式物理前置命令：`OpenMagazine / CloseMagazine / EjectTray / RetractTray`
（事件 `MagazineOpened/Closed/TrayEjected/TrayRetracted` 均携带任务ID用于 Saga 关联），
刻录完整动作链：RotateDrum→OpenMagazine→PickDisc→CloseMagazine→CarryMove→EjectTray→PlaceDisc→RetractTray→StartBurn。

关联标识：所有参与 Saga 编排的命令/事件统一携带 `任务ID`（DrumRotated、MagazineOpened/Closed、TrayEjected/TrayRetracted 已补齐）。

---

## 六、审计结论

1. **聚合字段全部通过 VIP 校验**：每个字段要么是身份/不可派生的硬件状态，要么是业务规则（规则1~6）的 enforcement 依据
2. **Task 达到最小化**：`taskId + taskType + discId + driveId + status`，位置全部派生
3. **命令去掉了 8 个可派生参数**：同一信息只保留一个权威来源，其余靠聚合解析
4. **读模型与五本台账一一对应**：无多余编码（driveCode 已删），无缺失（光盘台账补齐 status + currentLocation）
5. 事件作为「已发生事实」允许携带 witness 数据（时间、位置快照），服务于投影与审计

一处需知晓的权衡：`Magazine.slots` 与 `Disc.currentLocation` 是同一物理事实的两面，靠 `DiscPicked/DiscPlaced` 事件保持同步（投影级最终一致）；若后续发现漂移，可加对账事件。

---

## 七、评审修复记录（终版遗留矛盾闭合）

| # | 矛盾 | 修复 |
|---|------|------|
| 1 | `AlarmService → AlarmAcknowledged` 违反单一发布者 | 删除该事件。告警确认是**读模型操作**：`AcknowledgeAlarm` 命令直接置位 `AlarmView.acknowledged`，不产生领域事件 |
| 2 | 自动策略发人工命令 | `CompensationPolicy` 不再发 `RecoverDisc`；掉盘只告警等待。`RecoverDisc` 改由 **Operator** 发起 |
| 3 | StateSyncPolicy 分流不明 | Policy 描述显式按「来源/目标」分流：抓自槽位→ReleaseSlot；抓自抽片→ReleaseDrive；放入槽位→OccupySlot；放入抽片→LoadDrive |
| 4 | DiscMoved/DiscReturned 未进同步 | 两者均接入 StateSyncPolicy：移动→UpdateDiscLocation；归还原位→OccupySlot + UpdateDiscLocation |
| 5 | MoveTask 目标无落点 | Task 新增 **`targetLocation`（仅 taskType=移动时有效）**，CreateMoveTask 命令写入 |
| 6 | CancelTask 补偿链未接 | `TaskCancelled → CompensationPolicy → 释放已占资源 + ReleaseDeviceLock`；同时 `TaskCompleted → CompensationPolicy` 兜底释放执行锁 |

并发互斥：新增 **`Device.lockOwnerTaskId`** 执行权锁 + `AcquireDeviceLock / ReleaseDeviceLock` 命令 + `DeviceLockAcquired / DeviceLockRejected` 事件。Saga 首步抢锁，未获锁动作必败（DeviceLockRejected → 告警），任务终态必释放 —— 规则3由「软件互斥 + 物理互锁」双层保证。

Saga 分层（评审核心意见）：事件风暴图中的 Saga 只表达**业务里程碑**（预备→取盘装载→执行→归还→闭环）；具体硬件指令序列（OpenMagazine/EjectTray 等）标注为「流程设计层」，归 Saga 状态图/时序图表达（见 `docs/刻录流程图.puml` 等），事件风暴图不再连线。

---

## 八、定稿收尾（P0 归属 + 双触发/冗余边清理）

| # | 问题 | 修复 |
|---|------|------|
| P0 | PickDisc/PlaceDisc/ReturnDisc 多聚合箭头 | 全部只触达 **RobotArm**；Magazine/Drive 状态仅由 StateSyncPolicy 经 ReleaseSlot/OccupySlot/LoadDrive/ReleaseDrive 登记；归还前置校验由 Saga 发命令前查读模型完成 |
| 1 | ReleaseDeviceLock 双入口 | Saga 不再直发；**CompensationPolicy 是唯一发布者**（TaskCompleted/TaskFailed/TaskCancelled 扫尾），Receipt 闭环幂等 |
| 2 | ReleaseDrive 双语义 | 补偿路径改名 **`ForceReleaseDrive`**（失败兜底），正常离驱仍为 `ReleaseDrive` |
| 3 | MoveSaga 消费 DiscReturned 冗余边 | 已删除（MoveSaga 不产生归还） |
| 4 | DeviceLockRejected 两次进 AlarmService | 删除无标注那条，只保留「等待人工或稍后重派」一处 |
| 5 | 命令作为投影输入 | LoadDrive/ReleaseDrive → 读模型的两条边改为事实事件：DiscPlaced→装载登记、DiscPicked→释放登记 |
| 6 | PhysicalMotionStep 混在命令包 | 移出，改为 `PhysicalMotionNote` 注释：物理前置动作属流程设计层，事实由 MagazineOpened/Closed、TrayEjected/TrayRetracted 记录 |

至此本图定稿：**命令归属单一聚合、每个动作单一发布者、读模型只吃事件** —— 可作为"事件风暴 + 落地指导"基线。

---

## 九、终版同步（报告与模型口径对齐）

| 差异点 | 终版口径 |
|--------|----------|
| 物理前置命令 | `OpenMagazine / CloseMagazine / EjectTray / RetractTray` **已移出事件风暴命令包**，只在流程设计层（Saga 状态图/时序图）表达；其事实由 `MagazineOpened/Closed`、`TrayEjected/TrayRetracted` 事件记录。第五节"新增显式物理前置命令"以本节为准 |
| Task 字段 | `taskId + taskType + discId + driveId + targetLocation(仅移动) + status` —— 第六节"Task 最小化"漏了 `targetLocation`，以本节为准 |
| 命令统计口径 | 第六节"删了 8 个可派生参数"之后又新增 3 个命令：`AcquireDeviceLock / ReleaseDeviceLock（执行权锁，唯一入口=CompensationPolicy）`、`ForceReleaseDrive（失败兜底释放，区别于正常 ReleaseDrive）`；`ReturnDisc` 语义改为「启动还盘流程」，本身只触发 ReturnStarted，动作链由 Saga 归还阶段编排 |
| OptionalNote | `PhysicalMotionNote` 注释已删除（与底部 note 第 4 条重复） |
