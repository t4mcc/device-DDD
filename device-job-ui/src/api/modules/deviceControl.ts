import { del, get, post } from "@/api/deviceJob";
import type {
  ActivateDeviceParams,
  DeviceQuery,
  DeviceStatus,
  DeviceSummary,
  DiscStatus,
  DriveParams,
  DriveStatus,
  DrumStatus,
  MagazineParams,
  MagazineStatus,
  MoveRobotArmParams,
  PickDiscParams,
  PlaceDiscParams,
  RegisterDeviceParams,
  RobotParams,
  RobotStatus,
  RotateDrumParams
} from "@/api/interface/deviceControl";

// ==================== 设备状态查询（只读） ====================

/** 设备列表/Tab：只返回设备摘要 */
export const queryDevicesApi = () => get<DeviceSummary[]>(`/api/devices`);

/** 按 ID 查询完整设备详情 */
export const queryDeviceDetailApi = (deviceId: number) => get<DeviceStatus>(`/api/devices/${deviceId}`);

/** 添加设备（设备 ID 已存在则失败） */
export const createDeviceApi = (params: RegisterDeviceParams) => post<DeviceStatus>(`/api/devices`, params);

/** 删除设备（忙碌/持锁时后端拒绝） */
export const deleteDeviceApi = (deviceId: number) => del<void>(`/api/devices/${deviceId}`);

/** 设备综合状态（内部兼容接口，设备页不再使用） */
export const queryDeviceStatusApi = (params: DeviceQuery) => {
  return post<DeviceStatus>(`/api/devices/query/status`, params);
};

/** 转筒状态（当前对位列） */
export const queryDrumApi = (params: DeviceQuery) => {
  return post<DrumStatus>(`/api/devices/query/drum`, params);
};

/** 光驱台账 */
export const queryDrivesApi = (params: DeviceQuery) => {
  return post<DriveStatus[]>(`/api/devices/query/drives`, params);
};

/** 机械手台账 */
export const queryRobotsApi = (params: DeviceQuery) => {
  return post<RobotStatus[]>(`/api/devices/query/robots`, params);
};

/** 盘匣台账 */
export const queryMagazinesApi = (params: DeviceQuery) => {
  return post<MagazineStatus[]>(`/api/devices/query/magazines`, params);
};

/** 光盘台账 */
export const queryDiscsApi = (params: DeviceQuery) => {
  return post<DiscStatus[]>(`/api/devices/query/discs`, params);
};

// ==================== 设备机构手动控制 ====================

/** 注册/重新注册指定设备（ID 由应用层已有值通过路径传入） */
export const registerDeviceApi = (deviceId: number, params: RegisterDeviceParams) => {
  return post<DeviceStatus>(`/api/devices/${deviceId}/register`, params);
};

/** 激活/停用设备（纯状态变更，不创建任务） */
export const activateDeviceApi = (params: ActivateDeviceParams) => {
  return post<void>(`/api/devices/activate`, params);
};

/** 转筒旋转对位 */
export const rotateDrumApi = (params: RotateDrumParams) => {
  return post<void>(`/api/devices/drum/rotate`, params);
};

/** 转筒归位 */
export const homeDrumApi = (params: DeviceQuery) => {
  return post<void>(`/api/devices/drum/home`, params);
};

/** 拉开盘匣 */
export const openMagazineApi = (params: MagazineParams) => {
  return post<void>(`/api/devices/magazine/open`, params);
};

/** 关闭盘匣 */
export const closeMagazineApi = (params: MagazineParams) => {
  return post<void>(`/api/devices/magazine/close`, params);
};

/** 弹出光驱抽片 */
export const ejectTrayApi = (params: DriveParams) => {
  return post<void>(`/api/devices/drive/tray/eject`, params);
};

/** 收回光驱抽片 */
export const retractTrayApi = (params: DriveParams) => {
  return post<void>(`/api/devices/drive/tray/retract`, params);
};

/** 机械手归位 */
export const homeRobotArmApi = (params: RobotParams) => {
  return post<void>(`/api/devices/robot/home`, params);
};

/** 机械手移动到指定层 */
export const moveRobotArmApi = (params: MoveRobotArmParams) => {
  return post<void>(`/api/devices/robot/move`, params);
};

/** 机械手抓盘（列/层 → 后端解析盘片） */
export const pickDiscApi = (params: PickDiscParams) => {
  return post<void>(`/api/devices/robot/pick`, params);
};

/** 机械手放盘（交盘到光驱 / 归还盘匣） */
export const placeDiscApi = (params: PlaceDiscParams) => {
  return post<void>(`/api/devices/robot/place`, params);
};

/** 清除机械手故障 */
export const clearRobotFaultApi = (params: RobotParams) => {
  return post<void>(`/api/devices/robot/clear-fault`, params);
};

/** 清除光驱故障 */
export const clearDriveFaultApi = (params: DriveParams) => {
  return post<void>(`/api/devices/drive/clear-fault`, params);
};
