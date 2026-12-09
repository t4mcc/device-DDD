import type { DrumVO } from "@/api/interface/deviceControl";

export interface DeviceTab {
  id: number;
  name: string;
  model?: string;
  status: string;
  activated: boolean;
  online: boolean;
}

export interface SlotView {
  index: number;
  label: string;
  discId: number | null;
}

export interface MagazineView {
  id: number;
  column: number;
  layer: number;
  label: string;
  open: boolean;
  openState: string;
  slots: SlotView[];
  occupied: number;
  total: number;
}

export interface DriveView {
  id: number;
  label: string;
  status: string;
  discId: number | null;
  trayState: string;
  trayOpen: boolean;
}

export interface RobotView {
  status: string;
  carryingDiscId: number | null;
}

export interface DiscSideView {
  id: number;
  side: string;
  status: string;
  capacity: number;
  usableCapacity: number;
  usedCapacity: number;
  disabled: boolean;
  usagePercent: number;
}

export interface DiscView {
  id: number;
  code: string;
  model: string;
  faceUpSide: string;
  location: string;
  driveId: number | null;
  status: string;
  sides: DiscSideView[];
}

export interface DevicePageModel {
  id: number;
  name: string;
  model: string;
  ip: string;
  port: number;
  status: string;
  activated: boolean;
  online: boolean;
  drum: DrumVO;
  magazines: MagazineView[];
  drives: DriveView[];
  robot: RobotView | null;
  discs: DiscView[];
}

export type ResourceKind = "magazine" | "drive" | "robot" | "disc";

export interface ResourceSelection {
  kind: ResourceKind;
  id: number;
  deviceId: number;
}

export interface DeviceStatsModel {
  magazineCount: number;
  slotTotal: number;
  slotOccupied: number;
  slotFree: number;
  discCount: number;
  driveCount: number;
  robotStatus: string;
}
