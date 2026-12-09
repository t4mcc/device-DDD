import type {
  DeviceColumnVO,
  DeviceDetailVO,
  DeviceDiscVO,
  DeviceDriveVO,
  DeviceLayerVO,
  DeviceMagazineVO,
  DeviceRobotVO,
  DeviceSlotVO,
  DeviceSummaryVO,
  DiscSideVO
} from "@/api/interface/deviceControl";
import type {
  DeviceColumnView,
  DeviceLayerView,
  DevicePageModel,
  DeviceStatsModel,
  DeviceTab,
  DiscSideView,
  DriveView,
  MagazineView,
  RobotView,
  SlotDiscView,
  SlotView
} from "./types";

export function toDeviceTab(item: DeviceSummaryVO): DeviceTab {
  return {
    id: Number(item.deviceId),
    name: item.deviceName || `设备 ${item.deviceId}`,
    model: item.deviceModel || "",
    status: item.status || "OFFLINE",
    activated: item.active === true,
    online: item.status === "ONLINE"
  };
}

export function toDevicePage(summary: DeviceTab | undefined, detail: DeviceDetailVO): DevicePageModel {
  const columns = (detail.columns || []).map(toColumn);
  const magazines = columns.flatMap(column => column.layers.flatMap(layer => layer.magazines));
  const topology = detail.topology ?? {
    columns: 0,
    layers: 0,
    magazinesPerLayer: 0,
    slotsPerMagazine: 0
  };
  return {
    id: Number(detail.deviceId),
    name: detail.deviceName || summary?.name || `设备 ${detail.deviceId}`,
    model: detail.deviceModel || summary?.model || "-",
    ip: detail.deviceIp || "-",
    port: detail.devicePort ?? 0,
    status: detail.status || summary?.status || "OFFLINE",
    activated: detail.active === true,
    online: (detail.status || summary?.status) === "ONLINE",
    topology,
    drumStatus: detail.drumStatus || "UNKNOWN",
    currentColumn: detail.currentColumn ?? 0,
    magazineCount: detail.magazineCount ?? magazines.length,
    discCount: detail.discCount ?? 0,
    magazines,
    columns,
    drives: (detail.drives || []).map(toDrive),
    robot: detail.robot ? toRobot(detail.robot) : null
  };
}

function toColumn(column: DeviceColumnVO): DeviceColumnView {
  return {
    index: column.columnIndex,
    layers: (column.layers || []).map(toLayer)
  };
}

function toLayer(layer: DeviceLayerVO): DeviceLayerView {
  return {
    index: layer.layerIndex,
    magazines: (layer.magazines || []).map(toMagazine)
  };
}

function toMagazine(magazine: DeviceMagazineVO): MagazineView {
  return {
    id: Number(magazine.magazineId),
    column: magazine.columnIndex,
    layer: magazine.layerIndex,
    indexInLayer: magazine.magazineIndex,
    globalIndex: magazine.globalMagazineIndex,
    label: `盘匣 ${magazine.magazineIndex}`,
    open: magazine.openState === "OPEN",
    openState: magazine.openState || "CLOSED",
    occupied: magazine.occupiedCount,
    total: magazine.slotCount
  };
}

function toDrive(drive: DeviceDriveVO): DriveView {
  return {
    id: Number(drive.driveId),
    label: `光驱 ${drive.driveId}`,
    status: drive.status || "IDLE",
    discId: drive.currentDiscId == null ? null : Number(drive.currentDiscId),
    trayState: drive.trayState || "RETRACTED",
    trayOpen: drive.trayOpen === true
  };
}

function toRobot(robot: DeviceRobotVO): RobotView {
  return {
    status: robot.status || "UNKNOWN",
    carryingDiscId: robot.carryingDiscId == null ? null : Number(robot.carryingDiscId)
  };
}

export function toSlots(slots: DeviceSlotVO[]): SlotView[] {
  return (slots || []).map(slot => ({
    position: slot.position,
    state: slot.state || (slot.disc ? "OCCUPIED" : "EMPTY"),
    disc: slot.disc ? toSlotDisc(slot.disc) : null
  }));
}

function toSlotDisc(disc: DeviceDiscVO): SlotDiscView {
  return {
    id: Number(disc.discId),
    code: disc.discCode,
    model: disc.model || "-",
    faceUpSide: disc.faceUpSide || "A",
    sides: (disc.sides || []).map(toSide)
  };
}

function toSide(side: DiscSideVO): DiscSideView {
  const usable = side.usableCapacity ?? 0;
  const used = side.usedCapacity ?? 0;
  return {
    id: Number(side.discSideId),
    side: side.side,
    status: side.status,
    capacity: side.capacity ?? 0,
    usableCapacity: usable,
    usedCapacity: used,
    disabled: side.disabled === true,
    usagePercent: usable > 0 ? Math.round((used / usable) * 100) : 0
  };
}

export function toStats(device: DevicePageModel): DeviceStatsModel {
  const slotTotal = device.magazines.reduce((sum, magazine) => sum + magazine.total, 0);
  const slotOccupied = device.magazines.reduce((sum, magazine) => sum + magazine.occupied, 0);
  return {
    magazineCount: device.magazineCount,
    slotTotal,
    slotOccupied,
    slotFree: Math.max(0, slotTotal - slotOccupied),
    driveCount: device.drives.length,
    robotStatus: device.robot?.status || "UNKNOWN"
  };
}
