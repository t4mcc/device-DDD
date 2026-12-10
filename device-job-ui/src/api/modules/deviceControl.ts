import { del, get, post } from "@/api/deviceJob";
import type {
  ActivateDeviceParams,
  ConfirmDiscMediaParams,
  CreateDeviceParams,
  DeviceDetailVO,
  DeviceSlotVO,
  DeviceSummaryVO,
  DeviceVO,
  DiscModelVO,
  DriveParams,
  MagazineParams,
  MoveRobotArmParams,
  PickDiscParams,
  PlaceDiscParams,
  RobotParams,
  RotateDrumParams,
  SetDiscSidesEnabledParams
} from "@/api/interface/deviceControl";

/** 仅按设备标识的旧手动接口参数（设备页已改走任务接口）。 */
export interface DeviceQuery {
  deviceId: number;
}

// ==================== 设备查询（只读） ====================

/** 设备列表/Tab：只返回设备摘要 */
export const queryDevicesApi = () => get<DeviceSummaryVO[]>(`/api/devices`);

/** 按 ID 查询设备详情：列 → 层 → 盘匣 + 光驱/机械手 */
export const queryDeviceDetailApi = (deviceId: number) => get<DeviceDetailVO>(`/api/devices/${deviceId}`);

/** 盘匣槽位：打开盘匣抽屉时按需查询 */
export const queryMagazineSlotsApi = (magazineId: number) => get<DeviceSlotVO[]>(`/api/magazines/${magazineId}/slots`);

/** 3D 转筒页快照：与 WebSocket snapshot 共用的平铺结构 */
export const queryDeviceSnapshotApi = (deviceId: number) => get<DeviceVO>(`/api/devices/${deviceId}/snapshot`);

/** 光盘型号目录 */
export const queryDiscModelsApi = () => get<DiscModelVO[]>(`/api/discs/models`);

/** 批量确认光盘介质规格 */
export const confirmDiscMediaApi = (params: ConfirmDiscMediaParams) => post<void>(`/api/devices/discs/confirm-media`, params);

/** 批量启用/禁用盘面 */
export const setDiscSidesEnabledApi = (params: SetDiscSidesEnabledParams) => post<void>(`/api/disc-sides/enabled`, params);

// ==================== 设备增删与激活 ====================

/** 添加设备（设备 ID 已存在则失败） */
export const createDeviceApi = (params: CreateDeviceParams) => post<DeviceVO>(`/api/devices`, params);

/** 删除设备（忙碌/持锁时后端拒绝） */
export const deleteDeviceApi = (deviceId: number) => del<void>(`/api/devices/${deviceId}`);

/** 激活/停用设备（纯状态变更，不创建任务） */
export const activateDeviceApi = (params: ActivateDeviceParams) => {
  return post<void>(`/api/devices/activate`, params);
};

// ==================== 设备机构手动控制（旧接口） ====================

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
