// 设备控制 / 状态查询 —— 与后端 device-job-type 的 DTO/VO 对应

export interface DrumVO {
  deviceId: number;
  columns: number;
  layers: number;
  magazinesPerLayer: number;
  slotsPerMagazine: number;
  status: string; // ROTATING | LOCKED
  currentColumn: number; // 当前对准机械手的列（1 基）
}

export interface RobotVO {
  deviceId: number;
  status: string;
  carryingDiscId: number | null;
}

export interface DriveVO {
  deviceId: number;
  driveId: number;
  status: string;
  currentDiscId: number | null;
  trayState: string; // RETRACTED | EJECTED
  /** 抽片是否已弹出（后端判定，UI 直接执行托盘动作） */
  trayOpen?: boolean;
}

export interface MagazineVO {
  magazineId: number;
  columnNo: number | null;
  layerNo: number | null;
  openState: string; // CLOSED | OPEN
  slots: string;
  /** 是否已拉开（后端判定，UI 直接执行开合动作） */
  open?: boolean;
}

export interface DiscSideVO {
  discSideId: number;
  side: string;
  capacity: number;
  usableCapacity: number;
  usedCapacity: number;
  status: string;
  disabled: boolean;
}

export interface DiscVO {
  discId: number;
  discCode: string;
  serialNumber?: string | null;
  model?: string | null;
  faceUpSide: string;
  sides: DiscSideVO[];
  capacityBytes?: number | null;
  usableCapacityBytes?: number | null;
  usedCapacity?: number;
  status?: string;
  disabled?: boolean;
  currentLocation: string;
  currentDriveId: number | null;
}

/** 光盘型号目录项 */
export interface DiscModelVO {
  model: string;
  capacityPerSide: number;
  usableCapacityPerSide: number;
  sideCount: number;
}

export interface ConfirmDiscMediaParams {
  discIds: number[];
  model: string;
  status: string;
  side?: string;
}

export interface SetDiscSidesEnabledParams {
  sideIds: number[];
  enabled: boolean;
}

export interface InitializeSlotTaskParams {
  deviceId?: number;
  magazineId: number;
  slotIndex: number;
}

/** 设备摘要（GET /api/devices）：设备页签只使用摘要。 */
export interface DeviceSummaryVO {
  deviceId: string;
  deviceName: string;
  deviceModel: string;
  status: string;
  active: boolean;
}

/** 设备型号拓扑参数。 */
export interface DeviceTopologyVO {
  columns: number;
  layers: number;
  magazinesPerLayer: number;
  slotsPerMagazine: number;
}

/** 盘匣节点：位置、槽位统计与开合状态。 */
export interface DeviceMagazineVO {
  magazineId: string;
  columnIndex: number;
  layerIndex: number;
  magazineIndex: number;
  globalMagazineIndex: number;
  slotCount: number;
  occupiedCount: number;
  openState: string;
}

export interface DeviceLayerVO {
  layerIndex: number;
  magazines: DeviceMagazineVO[];
}

export interface DeviceColumnVO {
  columnIndex: number;
  layers: DeviceLayerVO[];
}

/** 槽位上的光盘。 */
export interface DeviceDiscVO {
  discId: string;
  discCode: string;
  model: string;
  faceUpSide: string;
  sides: DiscSideVO[];
}

/** 盘匣槽位；空槽位 disc 为 null。 */
export interface DeviceSlotVO {
  position: number;
  state: string;
  disc: DeviceDiscVO | null;
}

export interface DeviceDriveVO {
  driveId: string;
  status: string;
  trayState: string;
  trayOpen: boolean;
  currentDiscId: string | null;
}

export interface DeviceRobotVO {
  status: string;
  carryingDiscId: string | null;
}

/** 设备详情（GET /api/devices/{deviceId}）。 */
export interface DeviceDetailVO {
  deviceId: string;
  deviceName: string;
  deviceModel: string;
  deviceIp: string;
  devicePort: number;
  active: boolean;
  status: string;
  topology: DeviceTopologyVO;
  drumStatus: string;
  currentColumn: number;
  magazineCount: number;
  discCount: number;
  columns: DeviceColumnVO[];
  drives: DeviceDriveVO[];
  robot: DeviceRobotVO | null;
}

export interface DeviceVO {
  deviceId: number;
  ip: string;
  port: number;
  /** 设备型号（PLC 上报） */
  model?: string;
  status: string;
  /** 是否已激活（未激活不能下发任务） */
  activated?: boolean;
  /** 转筒：配置 + 状态 */
  drum: DrumVO;
  drives: DriveVO[];
  robot: RobotVO;
  magazines: MagazineVO[];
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

export interface CreateDeviceParams {
  deviceName?: string;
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
}

export interface ScanTaskParams {
  discId?: number;
  targetDriveId?: number;
}

export interface MigrateTaskParams {
  discId?: number;
  targetDriveId?: number;
}

export interface MoveTaskParams {
  discId?: number;
  targetDriveId?: number;
  targetMagazineId?: number;
  targetSlotIndex?: number;
}

export interface ReturnDriveDiscTaskParams {
  driveId: number;
}

export interface OpenMagazineTaskParams {
  deviceId: number;
  magazineId?: number;
}

export interface CloseMagazineTaskParams {
  deviceId: number;
  magazineId?: number;
}

export interface PickDiscTaskParams {
  deviceId: number;
  discId?: number;
}

export interface PlaceDiscTaskParams {
  deviceId: number;
  discId?: number;
  driveId?: number;
}

export interface EjectTrayTaskParams {
  deviceId: number;
  driveId?: number;
}

export interface RetractTrayTaskParams {
  deviceId: number;
  driveId?: number;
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
  driveId?: number;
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

// 任务查询
export interface TaskQueryParams {
  status?: string;
  taskType?: string;
  page?: number;
  size?: number;
}

export interface TaskSpecVO {
  type: string;
  params: Record<string, any>;
}

export interface TaskVO {
  taskId: number;
  taskCode?: string | null;
  taskType: string;
  spec?: TaskSpecVO | null;
  status: string;
  errorCode?: string | null;
  errorReason?: string | null;
  createTime?: string | null;
  updateTime?: string | null;
}

export interface TaskPageVO {
  items: TaskVO[];
  total: number;
  page: number;
  size: number;
}

export interface TaskSummaryVO {
  total: number;
  pending: number;
  running: number;
  success: number;
  failed: number;
  cancelled: number;
}

export interface ProcessSpecVO {
  type: string;
  params: Record<string, any>;
}

export interface TaskProcessVO {
  processId: number;
  taskId: number;
  processType: string;
  status: string;
  spec?: ProcessSpecVO | null;
}

export interface TaskDetailVO {
  task: TaskVO;
  processes: TaskProcessVO[];
}
