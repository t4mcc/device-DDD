## 1. 领域模型

- [x] 1.1 新增 `MoveTarget` sealed VO：`ToSlot(magazineId, slotIndex)`、`ToDrive(driveId)`
- [x] 1.2 `MoveSpec` 改为 `(discId, MoveTarget)`，从 `DiscDriveSpec` permits 中移除
- [x] 1.3 `TaskFactory.createMove` 改为接收 `MoveTarget`
- [x] 1.4 `MoveProcessSpec` 的源/目标改为结构化 `DiscLocation`

## 2. 任务创建与校验

- [x] 2.1 `DiscRepository` 新增按盘匣/槽位查询光盘
- [x] 2.2 `MoveTaskRequest` 增加可选 `targetMagazineId`、`targetSlotIndex`，保留 `targetDriveId`
- [x] 2.3 `TaskController` 映射目标槽位与目标光驱
- [x] 2.4 `TaskResourceResolver.resolveMove` 解析槽位/光驱目标，校验设备、槽位范围与占用
- [x] 2.5 `MoveTaskCreationStrategy` 从命令构造 `MoveTarget`
- [x] 2.6 旧请求兼容：只传 `discId + targetDriveId` 时按原盘匣目标解析
- [x] 2.7 `CreateTaskUseCaseImpl` 支持仅凭 `discId` 解析移盘宿主设备

## 3. 移盘执行

- [x] 3.1 `MoveTaskHandler.handle` 改为接收 `(Task, Process)`，从流程规格读取源/目标
- [x] 3.2 按方向分发 `SlotToSlot`、`SlotToDrive`、`DriveToSlot`
- [x] 3.3 执行前复查目标槽位为空，占用返回 `TARGET_SLOT_OCCUPIED`
- [x] 3.4 拒绝光驱→光驱、携带中、位置未知，返回明确错误码
- [x] 3.5 处理器只保存聚合与事件并返回 `DiscMoveResult`，不再置任务终态
- [x] 3.6 `MoveProcessExecutor` 改为执行流程而不是只传任务 ID
- [x] 3.7 删除空实现 `MovePositionService`

## 4. 流程生命周期

- [x] 4.1 源=目标时直接完成任务，不创建流程
- [x] 4.2 创建并保存 RUNNING 流程，记录真实源/目标
- [x] 4.3 成功后流程 COMPLETED、任务成功
- [x] 4.4 失败后流程 FAILED、任务按现有终态策略失败
- [x] 4.5 不新增自动重试、不新增位置未知/转人工分支

## 5. 编解码

- [x] 5.1 `TaskSpecCodec` 编码/解码 MOVE 目标（SLOT / DRIVE）
- [x] 5.2 `TaskSpecCodec` 兼容旧 `{discId, driveId}` 格式
- [x] 5.3 `ProcessSpecCodec` 编码/解码结构化源/目标位置
- [x] 5.4 `ProcessSpecCodec` 兼容旧 `sourceLocation/targetLocation` 字符串

## 6. 前端

- [x] 6.1 `MoveTaskParams` 增加可选 `targetMagazineId`、`targetSlotIndex`
- [x] 6.2 现有移盘到光驱/还盘调用保持可用，不做页面改版

## 7. 文档

- [x] 7.1 更新 `AGENTS.md`：MOVE 使用持久化移盘流程，失败由任务终态策略收敛，无自动重试

## 8. 验证

- [x] 8.1 后端 `./mvnw.cmd -pl device-job-app -am -DskipTests clean compile` 通过
- [x] 8.2 移盘到槽位、槽位→光驱、光驱→槽位相关测试已按新契约更新（未执行，遵循“不运行测试”要求）
- [x] 8.3 失败收敛相关测试已按新契约更新（未执行，遵循“不运行测试”要求）
- [ ] 8.4 接口冒烟：`POST /api/tasks/move` 带目标槽位与目标光驱（需重启后端）
- [x] 8.5 前端 `pnpm run type:check`、变更文件 ESLint 通过
- [x] 8.6 运行 `openspec.cmd validate adopt-vale-move-handling --strict`
