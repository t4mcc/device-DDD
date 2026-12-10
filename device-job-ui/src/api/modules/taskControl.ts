import { get, post } from "@/api/deviceJob";
import type {
  AcknowledgeAlarmParams,
  BurnTaskParams,
  CancelTaskParams,
  ClearDriveFaultTaskParams,
  ClearRobotFaultTaskParams,
  CloseMagazineTaskParams,
  EjectTrayTaskParams,
  HomeDrumTaskParams,
  HomeRobotArmTaskParams,
  InitializeSlotTaskParams,
  MigrateTaskParams,
  MoveRobotArmTaskParams,
  MoveTaskParams,
  OpenMagazineTaskParams,
  PickDiscTaskParams,
  PlaceDiscTaskParams,
  RecoverDiscParams,
  RetractTrayTaskParams,
  ReturnDriveDiscTaskParams,
  RotateDrumTaskParams,
  ScanTaskParams,
  TaskDetailVO,
  TaskPageVO,
  TaskQueryParams,
  TaskSummaryVO
} from "@/api/interface/deviceControl";

export interface TaskResult {
  taskId: number;
  taskType: string;
  status: string;
  errorCode?: string | null;
  errorReason?: string | null;
}

export const createBurnTaskApi = (params: BurnTaskParams) => post<TaskResult>(`/api/tasks/burn`, params);

export const createScanTaskApi = (params: ScanTaskParams) => post<TaskResult>(`/api/tasks/scan`, params);

export const createMigrateTaskApi = (params: MigrateTaskParams) => post<TaskResult>(`/api/tasks/migrate`, params);

export const createMoveTaskApi = (params: MoveTaskParams) => post<TaskResult>(`/api/tasks/move`, params);

export const createReturnDriveDiscTaskApi = (params: ReturnDriveDiscTaskParams) =>
  post<TaskResult>(`/api/tasks/drive/return`, params);

export const createOpenMagazineTaskApi = (params: OpenMagazineTaskParams) => post<TaskResult>(`/api/tasks/magazine/open`, params);

export const createCloseMagazineTaskApi = (params: CloseMagazineTaskParams) =>
  post<TaskResult>(`/api/tasks/magazine/close`, params);

export const createInitializeSlotTaskApi = (params: InitializeSlotTaskParams) =>
  post<TaskResult>(`/api/tasks/magazines/slots/initialize`, params);

export const createPickDiscTaskApi = (params: PickDiscTaskParams) => post<TaskResult>(`/api/tasks/disc/pick`, params);

export const createPlaceDiscTaskApi = (params: PlaceDiscTaskParams) => post<TaskResult>(`/api/tasks/disc/place`, params);

export const createEjectTrayTaskApi = (params: EjectTrayTaskParams) => post<TaskResult>(`/api/tasks/drive/eject`, params);

export const createRetractTrayTaskApi = (params: RetractTrayTaskParams) => post<TaskResult>(`/api/tasks/drive/retract`, params);

export const createRotateDrumTaskApi = (params: RotateDrumTaskParams) => post<TaskResult>(`/api/tasks/drum/rotate`, params);

export const createHomeDrumTaskApi = (params: HomeDrumTaskParams) => post<TaskResult>(`/api/tasks/drum/home`, params);

export const createMoveRobotArmTaskApi = (params: MoveRobotArmTaskParams) => post<TaskResult>(`/api/tasks/robot/move`, params);

export const createHomeRobotArmTaskApi = (params: HomeRobotArmTaskParams) => post<TaskResult>(`/api/tasks/robot/home`, params);

export const createClearRobotFaultTaskApi = (params: ClearRobotFaultTaskParams) =>
  post<TaskResult>(`/api/tasks/robot/clear-fault`, params);

export const createClearDriveFaultTaskApi = (params: ClearDriveFaultTaskParams) =>
  post<TaskResult>(`/api/tasks/drive/clear-fault`, params);

export const cancelTaskApi = (params: CancelTaskParams) => post<void>(`/api/tasks/cancel`, params);

export const recoverDiscApi = (params: RecoverDiscParams) => post<void>(`/api/tasks/disc/recover`, params);

export const acknowledgeAlarmApi = (params: AcknowledgeAlarmParams) => post<void>(`/api/tasks/alarm/ack`, params);

// ==================== 任务查询 ====================

/** 任务列表（分页 + 状态/类型筛选） */
export const getTaskListApi = (params?: TaskQueryParams) => get<TaskPageVO>(`/api/tasks`, params);

/** 任务状态汇总 */
export const getTaskSummaryApi = () => get<TaskSummaryVO>(`/api/tasks/summary`);

/** 任务详情（任务 + 流程记录） */
export const getTaskDetailApi = (taskId: number) => get<TaskDetailVO>(`/api/tasks/${taskId}`);
