## 1. 恢复公开 ID-only 契约

- [x] 1.1 `OpenMagazineTaskRequest`/`CloseMagazineTaskRequest` 恢复为 `(deviceId, magazineId)`
- [x] 1.2 `PickDiscTaskRequest` 恢复为 `(deviceId, discId)`
- [x] 1.3 `MoveTaskRequest`/`BurnTaskRequest`/`ScanTaskRequest`/`MigrateTaskRequest` 恢复为 `(discId, targetDriveId)`
- [x] 1.4 `PlaceDiscTaskRequest` 改为 `(deviceId, discId, driveId)`，移除目标坐标字段
- [x] 1.5 `TaskController` 移除位置字段映射；放盘仅传 `discId`/`driveId`，`driveId` 为空时由后端取原位
- [x] 1.6 公开 `TaskController` 不再向 `CreateTaskCommand` 设置 `sourceLocation`/`targetLocation`

## 2. UI 位置意图接口

- [x] 2.1 新增 `org.dxy.type.dto.task.ui` 请求 DTO：开合盘匣、取盘、移盘、刻录、扫描、回迁、放盘
- [x] 2.2 新增 `UiTaskController`，路径 `/api/ui/tasks/**`，子路径与公开任务接口一致
- [x] 2.3 UI 控制器把位置写入 `CreateTaskCommand.sourceLocation`，放盘写入 `driveId` 或留空取原位
- [x] 2.4 UI 控制器复用 `CreateTaskUseCase` 与 `TaskResourceResolver`，不复制校验或调度逻辑
- [x] 2.5 为 UI 控制器补测试：位置→命令映射、`targetType=SLOT` 不传 `driveId`

## 3. UI 客户端切换

- [x] 3.1 新增 UI 专用请求类型文件（或在 `taskControl.ts` 内定义），与公开类型分离
- [x] 3.2 `taskControl.ts` 创建任务接口改为 `/api/ui/tasks/**`
- [x] 3.3 确认 UI 仍只发送位置，不计算 `discId`/`magazineId`
- [x] 3.4 清理公开 `deviceControl.ts` 中为 UI 添加的位置字段

## 4. 验证与文档

- [x] 4.1 公开请求 DTO 的契约测试：JSON 不含坐标字段、仅含资源 ID
- [x] 4.2 后端编译：`.\mvnw.cmd -DskipTests compile`
- [x] 4.3 运行 `device-job-case`、`device-job-infrastructure` 相关单测
- [x] 4.4 UI 改动文件 scoped `vue-tsc` 与 ESLint 通过
- [x] 4.5 在控制器注释中说明 `/api/tasks/**` 为对外 ID 契约、`/api/ui/tasks/**` 仅内置 UI 使用
- [x] 4.6 运行 `openspec validate separate-ui-task-api`
