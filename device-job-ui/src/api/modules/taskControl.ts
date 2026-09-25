import { post } from "@/api/deviceJob";
import type {
  AcknowledgeAlarmParams,
  CancelTaskParams,
  CreateTaskParams,
  MoveTaskParams,
  RecoverDiscParams
} from "@/api/interface/deviceControl";

// ==================== 任务命令 ====================

export interface TaskResult {
  taskId: number;
  taskType: string;
  status: string;
}

/** 创建刻录任务 */
export const createBurnTaskApi = (params: CreateTaskParams) => {
  return post<TaskResult>(`/api/tasks/burn`, params);
};

/** 创建扫描任务 */
export const createScanTaskApi = (params: CreateTaskParams) => {
  return post<TaskResult>(`/api/tasks/scan`, params);
};

/** 创建回迁任务 */
export const createMigrateTaskApi = (params: CreateTaskParams) => {
  return post<TaskResult>(`/api/tasks/migrate`, params);
};

/** 创建单纯移动任务 */
export const createMoveTaskApi = (params: MoveTaskParams) => {
  return post<TaskResult>(`/api/tasks/move`, params);
};

/** 取消任务 */
export const cancelTaskApi = (params: CancelTaskParams) => {
  return post<void>(`/api/tasks/cancel`, params);
};

/** 恢复异常光盘 */
export const recoverDiscApi = (params: RecoverDiscParams) => {
  return post<void>(`/api/tasks/disc/recover`, params);
};

/** 确认告警 */
export const acknowledgeAlarmApi = (params: AcknowledgeAlarmParams) => {
  return post<void>(`/api/tasks/alarm/ack`, params);
};
