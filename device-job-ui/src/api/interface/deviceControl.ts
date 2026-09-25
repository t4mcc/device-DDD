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
}

export interface MagazineStatus {
  magazineId: number;
  columnNo: number | null;
  layerNo: number | null;
  openState: string; // CLOSED | OPEN
  slots: string;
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
  status: string;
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

export interface RegisterDeviceParams {
  deviceId?: number;
  ip: string;
  port: number;
  driveCount?: number;
  /** 是否按布局播种盘匣/光盘台账（默认 true） */
  seedResources?: boolean;
}

// 任务命令
export interface CreateTaskParams {
  taskId?: number;
  businessSource: string;
  targetDriveId?: number;
}

export interface MoveTaskParams {
  taskId?: number;
  businessSource: string;
  sourceColumn: number;
  sourceLayer: number;
  sourceSlot: number;
  sourceDiscIndex: number;
  targetColumn: number;
  targetLayer: number;
  targetSlot: number;
  targetDiscIndex: number;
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
