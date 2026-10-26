## Context

`Task.deviceId` 表示任务所属的整机设备，但字段名和 `DeviceId` 同时被光驱、盘匣等部件使用时的语义混在一起。整机设备是宿主设备，任务创建时由应用层根据 spec 中的光驱/盘匣反查写入，用于调度分组和整机资源锁，并在任务生命周期内不变。

本次只做命名和边界澄清，不改变任务资源模型（仍然只存 ID）。

## Goals / Non-Goals

**Goals:**

- `Task` 上整机设备字段命名为 `hostDeviceId`，与部件 ID 明确区分。
- 任务创建、持久化、事件、单步动作请求和处理器统一使用新名称。
- 数据库列同步改名，旧数据可平滑迁移。
- 保持任务资源仍存 ID，不引入实体引用。

**Non-Goals:**

- 不改 `DriveId` / `MagazineId` / `DiscId` 等部件 ID。
- 不改变任务状态机、调度逻辑、读模型协议或前端页面结构。
- 不改变 `/api/devices/*` 中部件级 deviceId 的既有语义。
- 不修改测试；测试按当前约定延后。

## Decisions

### 决策 1：使用 `hostDeviceId`

- 选择 `hostDeviceId` 而不是 `machineId`：
  - 类型已经是 `DeviceId`，`hostDeviceId` 与既有领域语言一致。
  - `machineId` 会引入第二套“机器”概念，容易和 `Device` 混淆。
- 字段注释固定说明：
  - 整机设备 ID
  - 创建时由应用层从 spec 中的部件（光驱/盘匣）反查写入
  - 用于调度分组和整机资源锁
  - 任务生命周期内不变

### 决策 2：任务级引用统一改名，部件级不动

- `Task.deviceId` → `Task.hostDeviceId`
- `Task.assignExecutor` → `Task.assignHostDevice`
- `TaskFactory` 中整机参数名、`TaskPO`、`TaskConverter`、`TaskDispatcher`、`MoveTaskHandler`、`DeviceActionTaskHandler` 同步改名。
- `DeviceActionTaskCreatedEvent.deviceId` → `hostDeviceId`。
- `CreateDeviceActionTaskCommand.deviceId` → `hostDeviceId`。
- `DeviceActionTaskRequest.deviceId` → `hostDeviceId`；HTTP 路径不变。
- `DriveId` / `MagazineId` / `DiscId` 及其请求字段不变。
- **理由**：任务级“宿主设备”与部件级“设备”在命名上分离，避免调用方误把光驱 ID 当整机 ID。

### 决策 3：数据库列重命名为 `host_device_id`

- 新增 Flyway `V41__rename_task_host_device_id.sql`：
  `ALTER TABLE task CHANGE COLUMN device_id host_device_id BIGINT NULL ...`
- `TaskPO.hostDeviceId` 对应 `host_device_id`。
- 旧数据保留数值，不做回填；旧列名只存在于迁移前。
- **理由**：如果只改 Java 字段而不改列，MyBatis 映射和后续维护仍会产生歧义。
- **备选**：保留 `device_id` 列并在 PO 上写 `@TableField("device_id")`。放弃，因为数据库层仍含混。

### 决策 4：应用层负责确定 hostDeviceId

- 单步动作请求显式携带 `hostDeviceId`。
- 其他任务由应用层根据部件（驱动/盘匣）反查宿主设备后调用 `assignHostDevice(hostDeviceId)`。
- 工厂不查仓储；不把实体对象写入 Task。
- **理由**：保持 TaskSpec ID 模型和聚合边界。

### 决策 5：兼容与迁移

- 前端单步动作请求参数改为 `hostDeviceId`。
- 旧客户端如果仍发送 `deviceId` 将无法绑定；这是本次 **BREAKING** 的请求字段变化。
- 领域事件字段改名属于内部契约变化；读模型和 HTTP 响应结构不变。
- **回滚**：重新执行迁移把 `host_device_id` 改回 `device_id`，并回退代码命名。

## Risks / Trade-offs

- **[请求字段 BREAKING]** → 同步更新前端和文档；接口路径不变。
- **[数据库迁移失败]** → 使用简单 `CHANGE COLUMN`，无数据转换；在迁移前备份。
- **[历史事件/日志仍叫 deviceId]** → 只影响旧日志检索，不参与运行逻辑。
- **[部件请求仍有 deviceId]** → 保留原语义，文档明确“部件接口的 deviceId 是设备归属，不是任务宿主字段”。
- **[测试未同步]** → 生产代码先编译通过，测试后续统一改名。

## Migration Plan

1. 新增 Flyway `V41__rename_task_host_device_id.sql`。
2. 重命名 Task / PO / converter / events / commands / request / handlers。
3. 更新单步动作前端请求参数。
4. 更新 AGENTS 和接口说明。
5. 回滚：迁移反向改名，代码回退。

## Open Questions

- `ProcessStartContext` 是否也把 `deviceId` 改名为 `hostDeviceId`？本次倾向不改，避免影响 PM 上下文和读模型；只改任务级字段。
- 旧客户端兼容是否需要同时接受 `deviceId` 和 `hostDeviceId`？当前不做兼容，保持字段语义清晰。
