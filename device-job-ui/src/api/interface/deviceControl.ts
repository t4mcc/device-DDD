// 设备控制 / 状态查询 —— 与后端 device-job-type 的 DTO/VO 对应

export interface DrumStatus {
  deviceId: number;
  drumStatus: string; // ROTATING | LOCKED
  currentColumn: number; // 当前对准机械手的列(0基)
  columnCount: number;
}

export interface RobotStatus {
  robotId: number;
  status: string;
  carryingDiscId: number | null;
  zPosition: number | null;
}

export interface DriveStatus {
  deviceId: number;
  driveId: number;
  status: string;
  currentDiscId: number | null;
  trayState: string; // RETRACTED | EJECTED
  /** 抽片是否已弹出（后端判定，UI 直接执行托盘动作） */
  trayOpen?: boolean;
}

export interface MagazineStatus {
  magazineId: number;
  columnNo: number | null;
  layerNo: number | null;
  openState: string; // CLOSED | OPEN
  slots: string;
  /** 是否已拉开（后端判定，UI 直接执行开合动作） */
  open?: boolean;
}

export interface DiscStatus {
  discId: number;
  discCode: string;
  status: string;
  currentLocation: string;
  currentDriveId: number | null;
}

export interface DeviceLayout {
  columns: number;
  layers: number;
  magazinesPerLayer: number;
  slotsPerMagazine: number;
  drives: number;
}

export interface DeviceStatus {
  deviceId: number;
  ip: string;
  port: number;
  /** 设备型号（PLC 上报） */
  model?: string;
  status: string;
  /** 是否已激活（未激活不能下发任务） */
  activated?: boolean;
  drumStatus: string;
  currentColumn: number;
  lockOwnerTaskId: number | null;
  layout: DeviceLayout;
  drives: DriveStatus[];
  robots: RobotStatus[];
  magazines: MagazineStatus[];
}

export interface DeviceQuery {
  deviceId: number;
}

export interface RotateDrumParams {
  deviceId: number;
  column: number;
}

export interface MagazineParams {
  deviceId: number;
  magazineId: number;
}

export interface DriveParams {
  deviceId: number;
  driveId: number;
}

export interface RobotParams {
  deviceId: number;
  robotId: number;
}

/** 机械手移动到指定盘匣（layer/slot 均 1 基） */
export interface MoveRobotArmParams extends RobotParams {
  layer: number;
  slot: number;
}

/** 机械手抓盘：从指定列/层/盘匣/盘位抓取 */
export interface PickDiscParams extends RobotParams {
  column: number;
  layer: number;
  slot: number;
  /** 盘位（1 基，匣内自上而下） */
  discIndex: number;
}

/** 机械手放盘：DRIVE=交盘到光驱（driveId 必填）；SLOT=按原位归还盘匣 */
export interface PlaceDiscParams extends RobotParams {
  targetType: "DRIVE" | "SLOT";
  driveId?: number;
}

export interface RegisterDeviceParams {
  deviceId?: number;
  ip: string;
  port: number;
}

export interface ActivateDeviceParams {
  deviceId?: number;
  activated: boolean;
}

// 任务命令
export interface BurnTaskParams {
  discId?: number;
  targetDriveId?: number;
  column?: number;
  layer?: number;
  slot?: number;
  discIndex?: number;
}

export interface ScanTaskParams {
  discId?: number;
  targetDriveId?: number;
  column?: number;
  layer?: number;
  slot?: number;
  discIndex?: number;
}

export interface MigrateTaskParams {
  discId?: number;
  targetDriveId?: number;
  column?: number;
  layer?: number;
  slot?: number;
  discIndex?: number;
}

export interface MoveTaskParams {
  discId?: number;
  targetDriveId: number;
  column?: number;
  layer?: number;
  slot?: number;
  discIndex?: number;
}

export interface OpenMagazineTaskParams {
  deviceId: number;
  magazineId?: number;
  column?: number;
  layer?: number;
  slot?: number;
}

export interface CloseMagazineTaskParams {
  deviceId: number;
  magazineId?: number;
  column?: number;
  layer?: number;
  slot?: number;
}

export interface PickDiscTaskParams {
  deviceId: number;
  discId?: number;
  column?: number;
  layer?: number;
  slot?: number;
  discIndex?: number;
}

export interface PlaceDiscTaskParams {
  deviceId: number;
  discId?: number;
  driveId?: number;
  targetType?: "DRIVE" | "SLOT";
  targetColumn?: number;
  targetLayer?: number;
  targetSlot?: number;
  targetDiscIndex?: number;
}

export interface EjectTrayTaskParams {
  deviceId: number;
  driveId: number;
}

export interface RetractTrayTaskParams {
  deviceId: number;
  driveId: number;
}

export interface RotateDrumTaskParams {
  deviceId: number;
  column: number;
}

export interface HomeDrumTaskParams {
  deviceId: number;
}

export interface MoveRobotArmTaskParams {
  deviceId: number;
  layer: number;
  slot: number;
}

export interface HomeRobotArmTaskParams {
  deviceId: number;
}

export interface ClearRobotFaultTaskParams {
  deviceId: number;
}

export interface ClearDriveFaultTaskParams {
  deviceId: number;
  driveId: number;
}
export interface CancelTaskParams {
  taskId: number;
  reason?: string;
}

export interface RecoverDiscParams {
  discId: number;
  column: number;
  layer: number;
  slot: number;
  discIndex: number;
  handler: string;
}

export interface AcknowledgeAlarmParams {
  alarmId: number;
  operatorId?: number;
}
