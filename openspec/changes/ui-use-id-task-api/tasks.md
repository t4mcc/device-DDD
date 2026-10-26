## 1. UI 改回 ID 交互

- [x] 1.1 删除 `device-job-ui/src/api/interface/uiTaskControl.ts`
- [x] 1.2 `taskControl.ts` 创建任务接口改回 `/api/tasks/**`，参数类型复用公开 ID 类型
- [x] 1.3 `useDrumAnimation.ts` 在 `applySnapshot` 重建 `magazineIds`、`slotDiscIds`、`carriedDiscId` 查表
- [x] 1.4 开合盘匣/取盘/移盘/刻录/交盘/还盘改为发送 ID；查不到时传空，不本地拦截
- [x] 1.5 确认仍无 `can*`、无 `:disabled`，失败后按钮可继续点击

## 2. 删除 UI 位置接口

- [x] 2.1 删除 `UiTaskController`
- [x] 2.2 删除 `org.dxy.type.dto.task.ui` 下全部请求 DTO
- [x] 2.3 删除 `UiTaskControllerTest`
- [x] 2.4 `CreateTaskCommand` 删除 `sourceLocation`，清理所有构造点
- [x] 2.5 `TaskResourceResolver` 删除位置解析，保留 ID 校验与携带盘片兜底
- [x] 2.6 更新 `TaskResourceResolverTest`，移除位置解析用例，保留显式 ID/无携带盘片用例

## 3. 验证

- [x] 3.1 后端编译：`.\mvnw.cmd -DskipTests compile`
- [x] 3.2 运行 `device-job-case`、`device-job-trigger`、`device-job-infrastructure` 相关单测
- [x] 3.3 UI 改动文件 scoped `vue-tsc` 通过
- [x] 3.4 UI 改动文件 ESLint 通过
- [x] 3.5 `PublicTaskRequestContractTest` 仍通过
- [x] 3.6 运行 `openspec validate ui-use-id-task-api`
- [x] 3.7 核对资源寻址请求只含 ID，后端执行链路从 DB 实体读取 `column/layer/slot` 驱动 PLC；`RotateDrum`/`MoveRobotArm` 机构命令除外
