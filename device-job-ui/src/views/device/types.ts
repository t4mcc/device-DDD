export interface DeviceTab {
  id: number;
  name: string;
  model: string;
  status: string;
  activated: boolean;
  online: boolean;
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

/** 槽位内的光盘：设备页只在盘匣抽屉里展示。 */
export interface SlotDiscView {
  id: number;
  code: string;
  model: string;
  faceUpSide: string;
  sides: DiscSideView[];
}

export interface SlotView {
  position: number;
  state: string;
  disc: SlotDiscView | null;
}

export interface MagazineView {
  id: number;
  column: number;
  layer: number;
  indexInLayer: number;
  globalIndex: number;
  label: string;
  open: boolean;
  openState: string;
  occupied: number;
  total: number;
}

export interface DeviceLayerView {
  index: number;
  magazines: MagazineView[];
}

export interface DeviceColumnView {
  index: number;
  layers: DeviceLayerView[];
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

export interface TopologyView {
  columns: number;
  layers: number;
  magazinesPerLayer: number;
  slotsPerMagazine: number;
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
  topology: TopologyView;
  drumStatus: string;
  currentColumn: number;
  magazineCount: number;
  discCount: number;
  magazines: MagazineView[];
  columns: DeviceColumnView[];
  drives: DriveView[];
  robot: RobotView | null;
}

export type ResourceKind = "drive" | "robot";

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
  driveCount: number;
  robotStatus: string;
}
