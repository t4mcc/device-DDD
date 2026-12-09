import type { DeviceSummary, DeviceVO, DiscSideVO, DiscVO, DriveVO, MagazineVO, RobotVO } from "@/api/interface/deviceControl";
import type {
  DevicePageModel,
  DeviceStatsModel,
  DeviceTab,
  DiscSideView,
  DiscView,
  DriveView,
  MagazineView,
  RobotView,
  SlotView
} from "./types";

export function toDeviceTab(item: DeviceSummary): DeviceTab {
  return {
    id: Number(item.deviceId),
    name: item.deviceName || `设备 ${item.deviceId}`,
    model: item.model,
    status: item.status || "OFFLINE",
    activated: item.activated !== false,
    online: item.status === "ONLINE"
  };
}

export function toDevicePage(summary: DeviceTab | undefined, detail: DeviceVO, discs: DiscVO[]): DevicePageModel {
  const drum = detail.drum;
  const slotsPerMagazine = drum?.slotsPerMagazine ?? 0;
  return {
    id: Number(detail.deviceId),
    name: summary?.name || `设备 ${detail.deviceId}`,
    model: detail.model || summary?.model || "-",
    ip: detail.ip || "-",
    port: detail.port ?? 0,
    status: detail.status || summary?.status || "OFFLINE",
    activated: detail.activated !== false,
    online: (detail.status || summary?.status) === "ONLINE",
    drum: drum || {
      deviceId: detail.deviceId,
      columns: 0,
      layers: 0,
      magazinesPerLayer: 0,
      slotsPerMagazine: 0,
      status: "UNKNOWN",
      currentColumn: 0
    },
    magazines: (detail.magazines || []).map(magazine => toMagazine(magazine, slotsPerMagazine)),
    drives: (detail.drives || []).map(toDrive),
    robot: detail.robot ? toRobot(detail.robot) : null,
    discs: (discs || []).map(toDisc)
  };
}

export function toStats(device: DevicePageModel): DeviceStatsModel {
  const slotTotal = device.magazines.reduce((sum, magazine) => sum + magazine.total, 0);
  const slotOccupied = device.magazines.reduce((sum, magazine) => sum + magazine.occupied, 0);
  return {
    magazineCount: device.magazines.length,
    slotTotal,
    slotOccupied,
    slotFree: Math.max(0, slotTotal - slotOccupied),
    discCount: device.discs.length,
    driveCount: device.drives.length,
    robotStatus: device.robot?.status || "UNKNOWN"
  };
}

export function parseSlots(value: string, total: number): SlotView[] {
  const occupied = new Map<number, number>();
  if (value) {
    value.split(",").forEach(part => {
      const [slotText, discText] = part.split(":");
      const index = Number(slotText);
      const discId = Number(discText);
      if (Number.isFinite(index) && Number.isFinite(discId)) {
        occupied.set(index, discId);
      }
    });
  }
  const count = Math.max(total, 0, ...Array.from(occupied.keys()));
  return Array.from({ length: count }, (_, offset) => {
    const index = offset + 1;
    return {
      index,
      label: `槽位 ${index}`,
      discId: occupied.get(index) ?? null
    };
  });
}

function toMagazine(magazine: MagazineVO, slotsPerMagazine: number): MagazineView {
  const column = magazine.columnNo ?? 0;
  const layer = magazine.layerNo ?? 0;
  const slots = parseSlots(magazine.slots, slotsPerMagazine);
  return {
    id: Number(magazine.magazineId),
    column,
    layer,
    label: `列 ${column} / 层 ${layer}`,
    open: magazine.open === true || magazine.openState === "OPEN",
    openState: magazine.openState || "CLOSED",
    slots,
    occupied: slots.filter(slot => slot.discId != null).length,
    total: slots.length
  };
}

function toDrive(drive: DriveVO): DriveView {
  return {
    id: Number(drive.driveId),
    label: `光驱 ${drive.driveId}`,
    status: drive.status || "IDLE",
    discId: drive.currentDiscId ?? null,
    trayState: drive.trayState || "RETRACTED",
    trayOpen: drive.trayOpen === true || drive.trayState === "EJECTED"
  };
}

function toRobot(robot: RobotVO): RobotView {
  return {
    status: robot.status || "IDLE",
    carryingDiscId: robot.carryingDiscId ?? null
  };
}

function toDisc(disc: DiscVO): DiscView {
  const sides = (disc.sides || []).map(toDiscSide);
  const faceUp = disc.faceUpSide || "A";
  const faceUpSide = sides.find(side => side.side === faceUp);
  return {
    id: Number(disc.discId),
    code: disc.discCode || `#${disc.discId}`,
    model: disc.model || "-",
    faceUpSide: faceUp,
    location: disc.currentLocation || "-",
    driveId: disc.currentDriveId ?? null,
    status: faceUpSide?.status || disc.status || "UNKNOWN",
    sides
  };
}

function toDiscSide(side: DiscSideVO): DiscSideView {
  const usable = side.usableCapacity ?? 0;
  return {
    id: Number(side.discSideId),
    side: side.side || "A",
    status: side.status || "UNUSED",
    capacity: side.capacity ?? 0,
    usableCapacity: usable,
    usedCapacity: side.usedCapacity ?? 0,
    disabled: side.disabled === true,
    usagePercent: usable > 0 ? Math.round(((side.usedCapacity ?? 0) / usable) * 100) : 0
  };
}
