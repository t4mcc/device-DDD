import { ref, reactive, computed, type Ref } from "vue";
import type { DrumModel, DrumLayout } from "./useDrumModel";
import { DRUM, driveY, drumAngleForColumn, magazineY } from "./useDrumModel";
import {
  activateDeviceApi,
  createDeviceApi,
  deleteDeviceApi,
  queryDeviceSnapshotApi,
  queryDevicesApi
} from "@/api/modules/deviceControl";
import {
  createBurnTaskApi,
  createClearDriveFaultTaskApi,
  createClearRobotFaultTaskApi,
  createCloseMagazineTaskApi,
  createEjectTrayTaskApi,
  createHomeDrumTaskApi,
  createHomeRobotArmTaskApi,
  createMoveRobotArmTaskApi,
  createMoveTaskApi,
  createOpenMagazineTaskApi,
  createPickDiscTaskApi,
  createPlaceDiscTaskApi,
  createRetractTrayTaskApi,
  createReturnDriveDiscTaskApi,
  createRotateDrumTaskApi
} from "@/api/modules/taskControl";
import type { TaskResult } from "@/api/modules/taskControl";
import type { DeviceVO, DeviceSummaryVO } from "@/api/interface/deviceControl";

export type DrumState = "idle" | "rotating";
export type ArmState = "idle" | "moving" | "grabbing" | "releasing";
export type DiscLocation = "magazine" | "arm" | "drive";
export type BurnState = "idle" | "burning" | "done";

/** 盘匣ID → 0基列/层/匣（后端播种顺序：列 → 层 → 匣） */
function magazineCoords(magazineId: number): { column: number; layer: number; slot: number } {
  const perLayer = DRUM.MAGAZINES_PER_LAYER;
  const t = Math.floor((magazineId - 1) / perLayer);
  return {
    column: Math.floor(t / DRUM.LAYERS),
    layer: t % DRUM.LAYERS,
    slot: (magazineId - 1) % perLayer
  };
}

const magazineKey = (column: number, layer: number, slot: number) => `${column}-${layer}-${slot}`;

export function useDrumAnimation(
  model: Ref<DrumModel | null>,
  options: { deviceId?: Ref<number>; onNeedSnapshot?: () => void } = {}
) {
  const deviceId = options.deviceId ?? ref(1);
  const drumState = ref<DrumState>("idle");
  const armState = ref<ArmState>("idle");
  const discLocation = ref<DiscLocation>("magazine");
  const burnState = ref<BurnState>("idle");
  const animationQueue: Array<{ event: string; payload: Record<string, unknown> }> = [];
  let animationDraining = false;
  const selectedColumn = ref(0);
  /** 选中的盘匣（0 基，按列内自上而下顺序：层×每层匣数） */
  const selectedMagazine = ref(0);
  /** 选中的盘位（0 基，匣内自上而下） */
  const selectedDisc = ref(0);
  const selectedDrive = ref(0);
  const loadedDrives = ref<number[]>([]);
  /** 快照光驱序号 → driveId */
  const driveIds = ref<number[]>([]);
  /** 后端设备摘要列表（Tab 数据） */
  const devices = ref<DeviceSummaryVO[]>([]);
  /** 详情请求序号：丢弃过期响应 */
  let detailRequestSeq = 0;
  /** 快照查表："列-层-匣" → magazineId */
  const magazineIds = ref<Record<string, number>>({});
  /** 快照查表："列-层-匣-盘位" → discId */
  const occupiedSlotDiscIds = ref<Record<string, number>>({});
  /** 机械手当前携带光盘 */
  const carriedDiscId = ref<number | null>(null);
  /** 抽片已弹出的光驱序号（与选中光驱解耦，切换选中仍正确显示） */
  const openTrays = ref<number[]>([]);
  /** 已拉开的盘匣（"列-层-匣"） */
  const openMagazines = ref<string[]>([]);
  const trayOpen = computed(() => openTrays.value.includes(selectedDrive.value));
  const magazineOpen = computed(() =>
    openMagazines.value.includes(magazineKey(selectedColumn.value, selectedLayer.value, selectedSlot.value))
  );
  /** 选中盘匣所在层（0 基） */
  const selectedLayer = computed(() => Math.floor(selectedMagazine.value / DRUM.MAGAZINES_PER_LAYER));
  /** 选中盘匣在该层的序号（0 基，自上而下） */
  const selectedSlot = computed(() => selectedMagazine.value % DRUM.MAGAZINES_PER_LAYER);
  /** 当前选中盘匣 ID（快照查表） */
  const selectedMagazineId = computed(
    () => magazineIds.value[magazineKey(selectedColumn.value, selectedLayer.value, selectedSlot.value)] ?? null
  );
  /** 当前选中盘位的光盘 ID（快照查表） */
  const selectedDiscId = computed(
    () =>
      occupiedSlotDiscIds.value[`${selectedColumn.value}-${selectedLayer.value}-${selectedSlot.value}-${selectedDisc.value}`] ??
      null
  );
  /** 每列盘匣总数 */
  const magazineCount = computed(() => layout.layers * layout.magazinesPerLayer);
  /** 每个盘匣的光盘数 */
  const discCount = computed(() => layout.slotsPerMagazine);

  // 后端交互态
  const loading = ref(false);
  const errorMessage = ref("");
  const backendOnline = ref(false);
  /** 是否已激活（未激活不能下发任务） */
  const deviceActivated = ref(false);
  /** 设备型号（注册时由 PLC 上报，后端返回） */
  const deviceModel = ref("");

  // 响应式布局（来自后端，驱动控件数量渲染）
  const layout = reactive({
    columns: DRUM.COLUMNS,
    layers: DRUM.LAYERS,
    magazinesPerLayer: DRUM.MAGAZINES_PER_LAYER,
    slotsPerMagazine: DRUM.DISCS_PER_MAGAZINE,
    drives: DRUM.DRIVES
  });

  function syncLayout() {
    layout.columns = DRUM.COLUMNS;
    layout.layers = DRUM.LAYERS;
    layout.magazinesPerLayer = DRUM.MAGAZINES_PER_LAYER;
    layout.slotsPerMagazine = DRUM.DISCS_PER_MAGAZINE;
    layout.drives = DRUM.DRIVES;
  }

  function easeInOutCubic(t: number): number {
    return t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
  }

  function tween(duration: number, onUpdate: (p: number) => void, onComplete?: () => void) {
    const start = performance.now();
    function tick() {
      const progress = Math.min((performance.now() - start) / duration, 1);
      onUpdate(progress);
      if (progress < 1) {
        requestAnimationFrame(tick);
      } else {
        onComplete?.();
      }
    }
    tick();
  }

  function refreshHighlight() {
    if (!model.value) return;
    for (let c = 0; c < DRUM.COLUMNS; c++) {
      for (let l = 0; l < DRUM.LAYERS; l++) {
        for (let m = 0; m < DRUM.MAGAZINES_PER_LAYER; m++) {
          model.value.setMagazineHighlight(c, l, m, false);
        }
      }
    }
    if (discLocation.value === "magazine") {
      model.value.setMagazineHighlight(selectedColumn.value, selectedLayer.value, selectedSlot.value, true);
      // 高亮选中的那张光盘
      model.value.setSelectedDisc(selectedColumn.value, selectedLayer.value, selectedSlot.value, selectedDisc.value);
    } else {
      model.value.setMagazineHighlight(selectedColumn.value, selectedLayer.value, selectedSlot.value, false);
      model.value.setSelectedDisc(-1, 0, 0, 0);
    }
  }

  /** 统一后端调用包装：命令成功 → 回调（播放动画/更新显示）；失败 → 提示，不播放动画 */
  async function run(action: () => Promise<unknown>, after?: () => void) {
    loading.value = true;
    errorMessage.value = "";
    try {
      await action();
      backendOnline.value = true;
      after?.();
    } catch (e: unknown) {
      const err = e as { msg?: string; message?: string };
      errorMessage.value = err?.msg || err?.message || "操作失败";
      backendOnline.value = false;
    } finally {
      loading.value = false;
    }
  }

  async function runTask(action: () => Promise<TaskResult>) {
    loading.value = true;
    errorMessage.value = "";
    try {
      const result = await action();
      backendOnline.value = true;
      if (result.status === "FAILED" || result.status === "CANCELLED") {
        errorMessage.value = result.errorReason || result.errorCode || "任务执行失败";
      }
    } catch (e: unknown) {
      const err = e as { msg?: string; message?: string };
      errorMessage.value = err?.msg || err?.message || "任务下发失败";
      backendOnline.value = false;
    } finally {
      loading.value = false;
    }
  }

  /** 先取设备摘要列表，再按激活 ID 取详情 */
  async function refresh() {
    if (!model.value) return;
    loading.value = true;
    errorMessage.value = "";
    try {
      const list = (await queryDevicesApi()) || [];
      devices.value = list;
      backendOnline.value = true;
      if (list.length === 0) {
        clearDeviceView();
        deviceId.value = 0;
        errorMessage.value = "暂无设备";
        return;
      }
      const active = list.find(d => Number(d.deviceId) === deviceId.value) ?? list[0];
      const activeId = Number(active.deviceId);
      if (deviceId.value !== activeId) {
        deviceId.value = activeId;
      }
      await loadDeviceDetail(activeId);
    } catch (e: unknown) {
      const err = e as { msg?: string; message?: string };
      errorMessage.value = err?.msg || err?.message || "查询失败";
      backendOnline.value = false;
    } finally {
      loading.value = false;
    }
  }

  async function refreshDevices() {
    devices.value = (await queryDevicesApi()) || [];
    return devices.value;
  }

  /** 只请求指定设备详情；过期响应直接丢弃。 */
  async function loadDeviceDetail(id: number) {
    if (!id) return null;
    const seq = ++detailRequestSeq;
    const detail = await queryDeviceSnapshotApi(id);
    if (seq !== detailRequestSeq || deviceId.value !== id) {
      return null;
    }
    if (!detail) {
      clearDeviceView();
      return null;
    }
    applySnapshot(detail);
    return detail;
  }

  /** 点击设备 Tab：只请求该设备详情 */
  async function selectDevice(id: number) {
    if (!id || id === deviceId.value) return;
    deviceId.value = id;
    loading.value = true;
    errorMessage.value = "";
    try {
      await loadDeviceDetail(id);
    } catch (e: unknown) {
      const err = e as { msg?: string; message?: string };
      errorMessage.value = err?.msg || err?.message || "查询设备失败";
      backendOnline.value = false;
    } finally {
      loading.value = false;
    }
  }

  /** 添加设备：刷新列表后切到新设备并请求详情 */
  async function createDevice(deviceName: string, ip: string, port: number) {
    loading.value = true;
    errorMessage.value = "";
    try {
      const created = await createDeviceApi({ deviceName, ip, port });
      backendOnline.value = true;
      await refreshDevices();
      if (created?.deviceId) {
        const createdId = Number(created.deviceId);
        deviceId.value = createdId;
        const detail = await loadDeviceDetail(createdId).catch(() => null);
        if (detail == null) {
          applySnapshot(created);
        }
      }
    } catch (e: unknown) {
      const err = e as { msg?: string; message?: string };
      errorMessage.value = err?.msg || err?.message || "添加设备失败";
      backendOnline.value = false;
    } finally {
      loading.value = false;
    }
  }

  /** 删除当前设备：关闭 Tab，激活相邻剩余 Tab 并请求详情 */
  async function deleteDevice() {
    if (!deviceId.value) return;
    const deletedId = deviceId.value;
    const removedIndex = devices.value.findIndex(d => Number(d.deviceId) === deletedId);
    loading.value = true;
    errorMessage.value = "";
    try {
      await deleteDeviceApi(deletedId);
      const list = (await queryDevicesApi()) || [];
      devices.value = list;
      clearDeviceView();
      detailRequestSeq++;
      if (list.length === 0) {
        deviceId.value = 0;
        return;
      }
      const nextIndex = Math.min(Math.max(removedIndex, 0), list.length - 1);
      const nextId = Number(list[nextIndex].deviceId);
      deviceId.value = nextId;
      await loadDeviceDetail(nextId);
    } catch (e: unknown) {
      const err = e as { msg?: string; message?: string };
      errorMessage.value = err?.msg || err?.message || "删除设备失败";
      backendOnline.value = false;
    } finally {
      loading.value = false;
    }
  }

  function clearDeviceView() {
    animationQueue.length = 0;
    drumState.value = "idle";
    armState.value = "idle";
    discLocation.value = "magazine";
    burnState.value = "idle";
    loadedDrives.value = [];
    openTrays.value = [];
    openMagazines.value = [];
    magazineIds.value = {};
    occupiedSlotDiscIds.value = {};
    driveIds.value = [];
    carriedDiscId.value = null;
    deviceModel.value = "";
    deviceActivated.value = false;
    if (model.value) {
      model.value.group.visible = false;
      model.value.setDrumAngle(drumAngleForColumn(0));
      model.value.setArmY(magazineY(0, 0));
      model.value.setGripperExtended(0);
      model.value.setGripperOpen(false);
      model.value.setDiscVisible(false);
      for (let i = 0; i < DRUM.DRIVES; i++) {
        model.value.setDriveLed(i, 0x333333, 0);
        model.value.setDriveLoaded(i, false);
      }
    }
  }

  /** 布局是否变化（变化才需要重建 3D 模型） */
  function layoutChanged(next: DrumLayout): boolean {
    return (
      next.columns !== layout.columns ||
      next.layers !== layout.layers ||
      next.magazinesPerLayer !== layout.magazinesPerLayer ||
      next.slotsPerMagazine !== layout.slotsPerMagazine ||
      next.drives !== layout.drives
    );
  }

  /**
   * 应用全量设备状态：查询接口与实时通道 snapshot 共用同一结构。
   * <p>仅在布局变化时重建 3D；重建或常态下把机械手恢复到选中盘匣，
   * 避免 snapshot 到达时把机械手"弹回"默认位置。</p>
   */
  function applySnapshot(status: DeviceVO) {
    if (!model.value || !status) return;
    animationQueue.length = 0;
    model.value.group.visible = true;
    deviceModel.value = status.model || "";
    deviceActivated.value = status.activated === true;
    const drum = status.drum;
    const drumLayout = drum
      ? ({
          ...drum,
          drives: (status.drives || []).length || DRUM.DRIVES
        } as DrumLayout)
      : null;
    if (drumLayout && layoutChanged(drumLayout)) {
      model.value.configure(drumLayout);
      syncLayout();
      // 重建后恢复选中光驱高亮
      model.value.setDriveSelected(selectedDrive.value);
    }
    if (typeof drum?.currentColumn === "number" && drumState.value === "idle") {
      selectedColumn.value = drum.currentColumn - 1;
      model.value.setDrumAngle(drumAngleForColumn(drum.currentColumn - 1));
      refreshHighlight();
    }
    // 机械手恢复到选中盘匣（本地动画进行中或携盘时不打断）
    if (armState.value === "idle" && discLocation.value !== "arm") {
      model.value.setArmY(magazineY(selectedLayer.value, selectedSlot.value));
    }
    // 光驱 ID 不连续，按快照顺序建立 序号 → driveId 映射
    driveIds.value = [...(status.drives || [])].sort((a, b) => Number(a.driveId) - Number(b.driveId)).map(d => Number(d.driveId));

    const occupied = new Set<number>();
    (status.drives || []).forEach(d => {
      const idx = driveIds.value.indexOf(Number(d.driveId));
      if (d.currentDiscId != null && idx >= 0) occupied.add(idx);
    });
    for (let i = 0; i < DRUM.DRIVES; i++) {
      model.value.setDriveLed(i, occupied.has(i) ? 0x5ab06a : 0x333333, occupied.has(i) ? 0.8 : 0);
      model.value.setDriveLoaded(i, occupied.has(i));
    }
    loadedDrives.value = Array.from(occupied)
      .filter(i => i >= 0 && i < DRUM.DRIVES)
      .sort((a, b) => a - b);

    // 抽片/盘匣开合：直接采用后端判定结果驱动 3D 动作（目标状态未变时不动，避免打断动画）
    const trays: number[] = [];
    (status.drives || []).forEach(d => {
      const idx = driveIds.value.indexOf(Number(d.driveId));
      if (idx < 0 || idx >= DRUM.DRIVES) return;
      const want = d.trayOpen === true;
      if (want !== openTrays.value.includes(idx)) model.value?.setDriveTrayOpen(idx, want);
      if (want) trays.push(idx);
    });
    openTrays.value = trays;

    // 盘匣按快照列/层分组，组内按 magazineId 排序；索引即匣内序号
    const groups = new Map<string, Array<{ magazineId: number; slots: string; open: boolean }>>();
    (status.magazines || []).forEach(mg => {
      const magazineId = Number(mg.magazineId);
      const coords =
        mg.columnNo != null && mg.layerNo != null
          ? { column: Number(mg.columnNo) - 1, layer: Number(mg.layerNo) - 1 }
          : magazineCoords(magazineId);
      const groupKey = `${coords.column}-${coords.layer}`;
      const list = groups.get(groupKey) ?? [];
      list.push({ magazineId, slots: String(mg.slots ?? ""), open: mg.open === true });
      groups.set(groupKey, list);
    });

    const magazineIdMap: Record<string, number> = {};
    const slotDiscMap: Record<string, number> = {};
    const magazines: string[] = [];
    groups.forEach((entries, groupKey) => {
      const [column, layer] = groupKey.split("-").map(Number);
      entries
        .sort((a, b) => a.magazineId - b.magazineId)
        .forEach((entry, slotIndex) => {
          const key = `${groupKey}-${slotIndex}`;
          magazineIdMap[key] = entry.magazineId;
          if (entry.open) magazines.push(key);
          if (entry.open !== openMagazines.value.includes(key)) {
            model.value?.setMagazineOpen(column, layer, slotIndex, entry.open);
          }
          for (const part of entry.slots.split(",")) {
            const [slotNo, discId] = part.split(":");
            if (!slotNo || !discId || !Number(discId)) continue;
            slotDiscMap[`${key}-${Number(slotNo) - 1}`] = Number(discId);
          }
        });
    });
    magazineIds.value = magazineIdMap;
    occupiedSlotDiscIds.value = slotDiscMap;
    openMagazines.value = magazines;

    const carried = status.robot?.carryingDiscId ?? null;
    carriedDiscId.value = carried != null ? Number(carried) : null;

    // 刻录/读写显示完全跟随后端光驱状态，不再本地计时
    const busy = (status.drives || []).some(d => String(d.status) === "BUSY");
    burnState.value = busy ? "burning" : "idle";
  }

  /**
   * 应用实时运动事件：只驱动本地动画，不再调用查询接口（状态一致性由 snapshot 保证）。
   */
  function applyEventNow(event: string, payload: Record<string, unknown>) {
    if (!model.value) return;
    switch (event) {
      case "DRUM_ROTATED": {
        const to = Number(payload.toColumn) - 1;
        if (Number.isFinite(to) && to !== selectedColumn.value) applyRotate(to);
        break;
      }
      case "ROBOT_ARM_MOVED": {
        // 本地动画进行中不打断
        if (armState.value !== "idle") break;
        const z = Number(payload.zPosition);
        if (!Number.isFinite(z) || z <= 0) break;
        // 后端 Z → 盘匣序号（层基准 100、匣偏移 10）
        const layer = Math.max(1, Math.floor(z / 100));
        const slot = Math.max(1, Math.round((z % 100) / 10) + 1);
        selectedMagazine.value = (layer - 1) * DRUM.MAGAZINES_PER_LAYER + (slot - 1);
        const targetY = magazineY(selectedLayer.value, selectedSlot.value);
        const startY = model.value.getArmY();
        if (Math.abs(targetY - startY) > 0.01) {
          armState.value = "moving";
          tween(
            300,
            p => model.value!.setArmY(startY + (targetY - startY) * easeInOutCubic(p)),
            () => {
              armState.value = "idle";
              refreshHighlight();
            }
          );
        } else {
          refreshHighlight();
        }
        break;
      }
      case "DISC_PICKED": {
        const fromDrive = discLocation.value === "drive";
        if (fromDrive) {
          const idx = selectedDrive.value;
          if (idx >= 0 && idx < DRUM.DRIVES) {
            loadedDrives.value = loadedDrives.value.filter(i => i !== idx);
            model.value.setDriveLoaded(idx, false);
            const busy = String(payload.status ?? "") === "BUSY";
            model.value.setDriveLed(idx, busy ? 0xe5a93a : 0x333333, busy ? 0.9 : 0);
            const driveArmY = driveY(idx);
            animateArmToY(driveArmY, 320, () => {
              armState.value = "grabbing";
              animateGripper(-0.9, 180);
              model.value?.setDiscVisible(true);
              model.value?.setDiscPosition(0, driveArmY, -2.4);
              window.setTimeout(() => {
                animateGripper(0, 180);
                armState.value = "idle";
              }, 240);
            });
          }
        }
        discLocation.value = "arm";
        if (payload.discId != null) {
          carriedDiscId.value = Number(payload.discId);
        }
        // 后端给出实际取盘的列/层/匣/位（positionKey: 列-层-匣-位）
        const parts = String(payload.sourceLocation ?? "")
          .split("-")
          .map(Number);
        if (parts.length === 4 && parts.every(Number.isFinite)) {
          const layer = parts[1] - 1;
          const slot = parts[2] - 1;
          selectedMagazine.value = layer * DRUM.MAGAZINES_PER_LAYER + slot;
          const sourceY = magazineY(layer, slot);
          animateArmToY(sourceY, 320, () => {
            armState.value = "grabbing";
            animateGripper(1.05, 180);
            model.value?.setDiscVisible(true);
            model.value?.setDiscPosition(0, sourceY, 1.2);
            window.setTimeout(() => {
              animateGripper(0, 180);
              armState.value = "idle";
            }, 240);
          });
          refreshHighlight();
        }
        break;
      }
      case "DISC_MOVED": {
        const targetType = String(payload.targetType ?? "");
        if (targetType === "SLOT") {
          const layer = Number(payload.targetLayer) - 1;
          const slot = Number(payload.targetMagazineSlot) - 1;
          if (Number.isFinite(layer) && Number.isFinite(slot)) {
            selectedMagazine.value = layer * DRUM.MAGAZINES_PER_LAYER + slot;
            const targetY = magazineY(layer, slot);
            model.value.setDiscVisible(true);
            animateArmToY(targetY, 460, () => {
              model.value?.setDiscPosition(0, targetY, 1.2);
              armState.value = "idle";
            });
          }
          break;
        }
        const targetDriveId = Number(payload.targetDriveId);
        const idx = driveIds.value.indexOf(targetDriveId);
        if (idx >= 0 && idx < DRUM.DRIVES) {
          const targetY = driveY(idx);
          model.value.setDiscVisible(true);
          animateArmToY(targetY, 460, () => {
            model.value?.setDiscPosition(0, targetY, -2.7);
            armState.value = "idle";
          });
        }
        break;
      }
      case "DISC_PLACED": {
        const targetType = String(payload.targetType ?? "");
        discLocation.value = targetType === "DRIVE" ? "drive" : "magazine";
        carriedDiscId.value = null;
        model.value.setDiscVisible(false);
        animateGripper(0, 180);
        if (targetType === "DRIVE" && payload.targetRef != null) {
          const idx = driveIds.value.indexOf(Number(payload.targetRef));
          if (idx >= 0 && idx < DRUM.DRIVES) {
            loadedDrives.value = Array.from(new Set([...loadedDrives.value, idx])).sort((a, b) => a - b);
            model.value.setDriveLoaded(idx, true);
            model.value.setDriveLed(idx, 0x5ab06a, 0.8);
          }
        }
        break;
      }
      case "TRAY_EJECTED": {
        const idx = driveIds.value.indexOf(Number(payload.driveId));
        if (idx >= 0 && idx < DRUM.DRIVES) {
          animateDriveTray(idx, true);
          model.value.setDriveLed(idx, 0xe5a93a, 0.9);
          openTrays.value = Array.from(new Set([...openTrays.value, idx]));
        }
        break;
      }
      case "TRAY_RETRACTED": {
        const idx = driveIds.value.indexOf(Number(payload.driveId));
        if (idx >= 0 && idx < DRUM.DRIVES) {
          animateDriveTray(idx, false);
          const loaded = loadedDrives.value.includes(idx);
          model.value.setDriveLed(idx, loaded ? 0x5ab06a : 0x333333, loaded ? 0.8 : 0);
          openTrays.value = openTrays.value.filter(i => i !== idx);
        }
        break;
      }
      case "MAGAZINE_OPENED":
      case "MAGAZINE_CLOSED": {
        const { column, layer, slot } = magazineCoords(Number(payload.magazineId));
        const open = event === "MAGAZINE_OPENED";
        animateMagazine(column, layer, slot, open);
        const key = magazineKey(column, layer, slot);
        openMagazines.value = open
          ? Array.from(new Set([...openMagazines.value, key]))
          : openMagazines.value.filter(k => k !== key);
        break;
      }
      case "BURN_STARTED": {
        const idx = driveIds.value.indexOf(Number(payload.driveId));
        burnState.value = "burning";
        if (idx >= 0 && idx < DRUM.DRIVES) model.value.setDriveLed(idx, 0xe5a93a, 0.9);
        break;
      }
      case "BURN_COMPLETED":
      case "BURN_FAILED": {
        const idx = driveIds.value.indexOf(Number(payload.driveId));
        burnState.value = "idle";
        if (event === "BURN_FAILED" && payload.errorReason) {
          errorMessage.value = String(payload.errorReason);
        }
        if (idx >= 0 && idx < DRUM.DRIVES) {
          const loaded = loadedDrives.value.includes(idx);
          model.value.setDriveLed(idx, loaded ? 0x5ab06a : 0x333333, loaded ? 0.8 : 0);
        }
        break;
      }
      case "DRIVE_STATUS_CHANGED": {
        const idx = driveIds.value.indexOf(Number(payload.driveId));
        const busy = String(payload.newStatus) === "BUSY";
        burnState.value = busy ? "burning" : "idle";
        if (idx >= 0 && idx < DRUM.DRIVES) {
          const loaded = loadedDrives.value.includes(idx);
          model.value.setDriveLed(idx, busy ? 0xe5a93a : loaded ? 0x5ab06a : 0x333333, busy ? 0.9 : loaded ? 0.8 : 0);
        }
        break;
      }
      default:
        break;
    }
  }

  /** 串行消费实时事件；队列过长时丢弃中间事件并请求快照校准。 */
  function applyEvent(event: string, payload: Record<string, unknown>) {
    if (!model.value) return;
    if (animationQueue.length >= 20) {
      animationQueue.length = 0;
      options.onNeedSnapshot?.();
      return;
    }
    animationQueue.push({ event, payload });
    void drainAnimationQueue();
  }

  async function drainAnimationQueue() {
    if (animationDraining) return;
    animationDraining = true;
    while (animationQueue.length > 0) {
      const item = animationQueue.shift();
      if (!item) break;
      applyEventNow(item.event, item.payload);
      await new Promise(resolve => window.setTimeout(resolve, animationDelay(item.event)));
    }
    animationDraining = false;
  }

  function animationDelay(event: string): number {
    if (event === "DRUM_ROTATED") return 600;
    if (event === "ROBOT_STATE_CHANGED") return 300;
    if (event === "DISC_PICKED") return 700;
    if (event === "DISC_MOVED") return 500;
    if (event === "DISC_PLACED") return 450;
    if (event === "TRAY_EJECTED" || event === "TRAY_RETRACTED") return 450;
    if (event === "MAGAZINE_OPENED" || event === "MAGAZINE_CLOSED") return 450;
    return 0;
  }

  /** 激活设备：纯状态变更，不创建任务 */
  function activateDevice() {
    void run(
      () => activateDeviceApi({ deviceId: deviceId.value, activated: true }),
      () => {
        deviceActivated.value = true;
      }
    );
  }

  // ── 本地动画（命令成功后播放） ──

  function applyRotate(column: number) {
    if (!model.value) return;
    selectedColumn.value = column;
    drumState.value = "rotating";
    const start = model.value.getDrumAngle();
    const target = drumAngleForColumn(column);
    tween(
      700,
      p => {
        model.value!.setDrumAngle(start + (target - start) * easeInOutCubic(p));
      },
      () => {
        drumState.value = "idle";
        refreshHighlight();
      }
    );
  }

  // ── 机构控制（调后端） ──

  function rotateToColumn(column: number) {
    void runTask(() => createRotateDrumTaskApi({ deviceId: deviceId.value, column: column + 1 }));
  }

  function homeDrum() {
    void runTask(() => createHomeDrumTaskApi({ deviceId: deviceId.value }));
  }

  function homeRobotArm() {
    void runTask(() => createHomeRobotArmTaskApi({ deviceId: deviceId.value }));
  }

  /** 抽片滑出/滑回动画（命令成功或收到推送时播放） */
  function animateArmToY(targetY: number, duration = 350, onComplete?: () => void) {
    if (!model.value) return;
    const startY = model.value.getArmY();
    if (Math.abs(targetY - startY) < 0.01) {
      onComplete?.();
      return;
    }
    armState.value = "moving";
    tween(
      duration,
      p => model.value?.setArmY(startY + (targetY - startY) * easeInOutCubic(p)),
      () => {
        armState.value = "idle";
        onComplete?.();
      }
    );
  }

  function animateGripper(z: number, duration = 220) {
    if (!model.value) return;
    const start = model.value.getGripperExtended();
    tween(duration, p => model.value?.setGripperExtended(start + (z - start) * easeInOutCubic(p)));
  }

  function animateDriveTray(index: number, open: boolean) {
    if (!model.value) return;
    const from = open ? 0 : 1;
    const to = open ? 1 : 0;
    tween(450, p => model.value?.setDriveTrayOffset(index, from + (to - from) * easeInOutCubic(p)));
  }

  /** 盘匣拉出/推回动画 */
  function animateMagazine(column: number, layer: number, slot: number, open: boolean) {
    if (!model.value) return;
    const from = open ? 0 : 1;
    const to = open ? 1 : 0;
    tween(450, p => model.value?.setMagazineOffset(column, layer, slot, from + (to - from) * easeInOutCubic(p)));
  }

  function openMagazine() {
    const magazineId = selectedMagazineId.value ?? undefined;
    void runTask(() => createOpenMagazineTaskApi({ deviceId: deviceId.value, magazineId }));
  }

  function closeMagazine() {
    const magazineId = selectedMagazineId.value ?? undefined;
    void runTask(() => createCloseMagazineTaskApi({ deviceId: deviceId.value, magazineId }));
  }

  /** 弹出抽片：任务执行成功后由 WebSocket 事件驱动动画 */
  function ejectTray() {
    const driveId = driveIds.value[selectedDrive.value];
    void runTask(() => createEjectTrayTaskApi({ deviceId: deviceId.value, driveId }));
  }

  /** 收回抽片：任务执行成功后由 WebSocket 事件驱动动画 */
  function retractTray() {
    const driveId = driveIds.value[selectedDrive.value];
    void runTask(() => createRetractTrayTaskApi({ deviceId: deviceId.value, driveId }));
  }

  function clearRobotFault() {
    void runTask(() => createClearRobotFaultTaskApi({ deviceId: deviceId.value }));
  }

  function clearDriveFault() {
    const driveId = driveIds.value[selectedDrive.value];
    void runTask(() => createClearDriveFaultTaskApi({ deviceId: deviceId.value, driveId }));
  }

  // ── 机械手动作（全部走后端同步命令：成功才播本地动画） ──

  /** 机械手移动到指定盘匣（按列内顺序，最小步进＝1 个盘匣） */
  function moveArmToMagazine(index: number) {
    const layer = Math.floor(index / DRUM.MAGAZINES_PER_LAYER) + 1;
    const slot = (index % DRUM.MAGAZINES_PER_LAYER) + 1;
    void runTask(() => createMoveRobotArmTaskApi({ deviceId: deviceId.value, layer, slot }));
  }

  /** 按层移动：一次跨 5 个盘匣（保持当前匣内序号） */
  function moveArmByLayer(delta: number) {
    const targetLayer = selectedLayer.value + delta;
    moveArmToMagazine(targetLayer * DRUM.MAGAZINES_PER_LAYER + selectedSlot.value);
  }

  /** 选择盘匣内的第几张光盘 */
  function selectDisc(index: number) {
    if (index < 0 || index >= discCount.value) return;
    selectedDisc.value = index;
    refreshHighlight();
  }

  /** 抓取当前选中盘位的光盘（是否可抓由后端判断） */
  function pickDisc() {
    const discId = selectedDiscId.value ?? undefined;
    void runTask(() => createPickDiscTaskApi({ deviceId: deviceId.value, discId }));
  }

  function selectDrive(index: number) {
    selectedDrive.value = index;
    model.value?.setDriveSelected(index);
  }

  /**
   * 一键移盘（装盘）：盘匣槽位 → 选中光驱。
   * <p>动作序列由后端 MoveSaga 执行（盘匣弹出 → 取盘 → 盘匣关闭 → 光驱弹出 → 放盘 → 光驱关闭），
   * 页面不本地模拟，动画由 WebSocket 事件驱动。</p>
   */
  function moveDiscToDrive() {
    const discId = selectedDiscId.value ?? undefined;
    const targetDriveId = driveIds.value[selectedDrive.value];
    void runTask(() => createMoveTaskApi({ discId, targetDriveId }));
  }

  /** 向后交盘到选中光驱（携带盘片由快照/事件查表） */
  function deliverToDrive() {
    const discId = carriedDiscId.value ?? selectedDiscId.value ?? undefined;
    const driveId = driveIds.value[selectedDrive.value];
    void runTask(() => createPlaceDiscTaskApi({ deviceId: deviceId.value, discId, driveId }));
  }

  /** 开始刻录：提交光盘 ID 与目标光驱，刻录进度由后端事件驱动 */
  function startBurn() {
    const discId = selectedDiscId.value ?? undefined;
    const targetDriveId = driveIds.value[selectedDrive.value];
    void runTask(() => createBurnTaskApi({ discId, targetDriveId }));
  }

  /** 机械手还盘：后端按携带盘片的原位归还 */
  function returnDisc() {
    const discId = carriedDiscId.value ?? selectedDiscId.value ?? undefined;
    void runTask(() => createPlaceDiscTaskApi({ deviceId: deviceId.value, discId }));
  }

  /** 光驱还盘：将当前选中光驱内的光盘还回其原盘匣槽位 */
  function returnDriveDisc() {
    const driveId = driveIds.value[selectedDrive.value];
    void runTask(() => createReturnDriveDiscTaskApi({ driveId }));
  }

  /** 重置：只发送归位任务，界面状态由快照/事件校正 */
  function resetAll() {
    selectedColumn.value = 0;
    selectedMagazine.value = 0;
    selectedDrive.value = 0;
    void runTask(() => createHomeDrumTaskApi({ deviceId: deviceId.value }));
    void runTask(() => createHomeRobotArmTaskApi({ deviceId: deviceId.value }));
  }

  return {
    drumState,
    armState,
    discLocation,
    burnState,
    selectedColumn,
    selectedLayer,
    selectedSlot,
    selectedMagazine,
    selectedDisc,
    magazineCount,
    discCount,
    selectedDrive,
    loadedDrives,
    trayOpen,
    magazineOpen,
    loading,
    errorMessage,
    backendOnline,
    deviceActivated,
    deviceModel,
    layout,
    devices,
    refresh,
    refreshDevices,
    selectDevice,
    createDevice,
    deleteDevice,
    applySnapshot,
    applyEvent,
    activateDevice,
    rotateToColumn,
    homeDrum,
    homeRobotArm,
    openMagazine,
    closeMagazine,
    ejectTray,
    retractTray,
    clearRobotFault,
    clearDriveFault,
    moveArmToMagazine,
    moveArmByLayer,
    selectDisc,
    pickDisc,
    selectDrive,
    deliverToDrive,
    moveDiscToDrive,
    startBurn,
    returnDriveDisc,
    returnDisc,
    resetAll
  };
}
