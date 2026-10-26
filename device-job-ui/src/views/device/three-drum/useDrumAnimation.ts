import { ref, reactive, computed, type Ref } from "vue";
import type { DrumModel, DrumLayout } from "./useDrumModel";
import { DRUM, drumAngleForColumn, magazineY } from "./useDrumModel";
import { activateDeviceApi, queryDeviceStatusApi, registerDeviceApi } from "@/api/modules/deviceControl";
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
  createRotateDrumTaskApi
} from "@/api/modules/taskControl";
import type { TaskResult } from "@/api/modules/taskControl";
import type { DeviceStatus } from "@/api/interface/deviceControl";

export type DrumState = "idle" | "rotating";
export type ArmState = "idle" | "moving" | "grabbing" | "releasing";
export type DiscLocation = "magazine" | "arm" | "drive";
export type BurnState = "idle" | "burning" | "done";

// 演示约定：单设备/单机械手；光驱ID = 序号(1基)；盘匣ID 默认 1
const DEVICE_ID = 1;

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

export function useDrumAnimation(model: Ref<DrumModel | null>, options: { onNeedSnapshot?: () => void } = {}) {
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
  /** 每列盘匣总数 */
  const magazineCount = computed(() => layout.layers * layout.magazinesPerLayer);
  /** 每个盘匣的光盘数 */
  const discCount = computed(() => layout.slotsPerMagazine);

  // 后端交互态
  const loading = ref(false);
  const errorMessage = ref("");
  const backendOnline = ref(false);
  const deviceReady = ref(false);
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

  /** 兜底/手动刷新：查询一次综合状态（正常由实时通道推送驱动，不再轮询） */
  async function refresh() {
    if (!model.value) return;
    loading.value = true;
    errorMessage.value = "";
    try {
      const status = await queryDeviceStatusApi({ deviceId: DEVICE_ID });
      backendOnline.value = true;
      if (!status) {
        deviceReady.value = false;
        errorMessage.value = "设备未注册，请先「注册设备」";
        return;
      }
      applySnapshot(status);
    } catch (e: unknown) {
      const err = e as { msg?: string; message?: string };
      errorMessage.value = err?.msg || err?.message || "查询失败";
      backendOnline.value = false;
    } finally {
      loading.value = false;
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
  function applySnapshot(status: DeviceStatus) {
    if (!model.value || !status) return;
    animationQueue.length = 0;
    deviceReady.value = true;
    deviceModel.value = status.model || "";
    deviceActivated.value = status.activated === true;
    if (status.layout && layoutChanged(status.layout as DrumLayout)) {
      model.value.configure(status.layout as DrumLayout);
      syncLayout();
      // 重建后恢复选中光驱高亮
      model.value.setDriveSelected(selectedDrive.value);
    }
    if (typeof status.currentColumn === "number" && drumState.value === "idle") {
      selectedColumn.value = status.currentColumn;
      model.value.setDrumAngle(drumAngleForColumn(status.currentColumn));
      refreshHighlight();
    }
    // 机械手恢复到选中盘匣（本地动画进行中或携盘时不打断）
    if (armState.value === "idle" && discLocation.value !== "arm") {
      model.value.setArmY(magazineY(selectedLayer.value, selectedSlot.value));
    }
    const occupied = new Set<number>();
    (status.drives || []).forEach(d => {
      if (d.currentDiscId != null) occupied.add(Number(d.driveId) - 1);
    });
    for (let i = 0; i < DRUM.DRIVES; i++) {
      model.value.setDriveLed(i, occupied.has(i) ? 0x5ab06a : 0x333333, occupied.has(i) ? 0.8 : 0);
    }
    loadedDrives.value = Array.from(occupied)
      .filter(i => i >= 0 && i < DRUM.DRIVES)
      .sort((a, b) => a - b);

    // 抽片/盘匣开合：直接采用后端判定结果驱动 3D 动作（目标状态未变时不动，避免打断动画）
    const trays: number[] = [];
    (status.drives || []).forEach(d => {
      const idx = Number(d.driveId) - 1;
      if (idx < 0 || idx >= DRUM.DRIVES) return;
      const want = d.trayOpen === true;
      if (want !== openTrays.value.includes(idx)) model.value?.setDriveTrayOpen(idx, want);
      if (want) trays.push(idx);
    });
    openTrays.value = trays;

    const magazines: string[] = [];
    (status.magazines || []).forEach(mg => {
      const { column, layer, slot } = magazineCoords(Number(mg.magazineId));
      const key = magazineKey(column, layer, slot);
      const want = mg.open === true;
      if (want !== openMagazines.value.includes(key)) model.value?.setMagazineOpen(column, layer, slot, want);
      if (want) magazines.push(key);
    });
    openMagazines.value = magazines;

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
        const to = Number(payload.toColumn);
        if (Number.isFinite(to) && to !== selectedColumn.value) applyRotate(to);
        break;
      }
      case "ROBOT_STATE_CHANGED": {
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
        discLocation.value = "arm";
        // 后端给出实际取盘的列/层/匣/位（positionKey: 列-层-匣-位）
        const parts = String(payload.sourceLocation ?? "")
          .split("-")
          .map(Number);
        if (parts.length === 4 && parts.every(Number.isFinite)) {
          selectedMagazine.value = (parts[1] - 1) * DRUM.MAGAZINES_PER_LAYER + (parts[2] - 1);
          refreshHighlight();
        }
        break;
      }
      case "DISC_PLACED":
        discLocation.value = String(payload.targetType ?? "") === "DRIVE" ? "drive" : "magazine";
        break;
      case "TRAY_EJECTED": {
        const idx = Number(payload.driveId) - 1;
        if (idx >= 0 && idx < DRUM.DRIVES) {
          animateDriveTray(idx, true);
          model.value.setDriveLed(idx, 0xe5a93a, 0.9);
          openTrays.value = Array.from(new Set([...openTrays.value, idx]));
        }
        break;
      }
      case "TRAY_RETRACTED": {
        const idx = Number(payload.driveId) - 1;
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
        const idx = Number(payload.driveId) - 1;
        burnState.value = "burning";
        if (idx >= 0 && idx < DRUM.DRIVES) model.value.setDriveLed(idx, 0xe5a93a, 0.9);
        break;
      }
      case "BURN_COMPLETED":
      case "BURN_FAILED": {
        const idx = Number(payload.driveId) - 1;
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
        const idx = Number(payload.driveId) - 1;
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
    if (event === "TRAY_EJECTED" || event === "TRAY_RETRACTED") return 450;
    if (event === "MAGAZINE_OPENED" || event === "MAGAZINE_CLOSED") return 450;
    return 0;
  }

  /** 注册设备（型号由 PLC 返回，后端按型号默认配置建档）；返回完整设备信息，按其布局渲染 */
  async function registerDevice(deviceId: number, ip: string, port: number) {
    loading.value = true;
    errorMessage.value = "";
    try {
      const status = await registerDeviceApi({ deviceId, ip, port });
      backendOnline.value = true;
      if (status && model.value) {
        deviceReady.value = true;
        deviceModel.value = status.model || "";
        deviceActivated.value = status.activated === true;
        model.value.configure(status.layout as DrumLayout);
        syncLayout();
        model.value.setDriveSelected(selectedDrive.value);
      }
    } catch (e: unknown) {
      const err = e as { msg?: string; message?: string };
      errorMessage.value = err?.msg || err?.message || "注册设备失败";
      backendOnline.value = false;
      loading.value = false;
      return;
    } finally {
      loading.value = false;
    }
    await refresh();
  }

  /** 激活设备：纯状态变更，不创建任务 */
  function activateDevice() {
    void run(
      () => activateDeviceApi({ deviceId: DEVICE_ID, activated: true }),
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
    void runTask(() => createRotateDrumTaskApi({ deviceId: DEVICE_ID, column }));
  }

  function homeDrum() {
    void runTask(() => createHomeDrumTaskApi({ deviceId: DEVICE_ID }));
  }

  function homeRobotArm() {
    void runTask(() => createHomeRobotArmTaskApi({ deviceId: DEVICE_ID }));
  }

  /** 抽片滑出/滑回动画（命令成功或收到推送时播放） */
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
    const column = selectedColumn.value + 1;
    const layer = selectedLayer.value + 1;
    const slot = selectedSlot.value + 1;
    void runTask(() => createOpenMagazineTaskApi({ deviceId: DEVICE_ID, column, layer, slot }));
  }

  function closeMagazine() {
    const column = selectedColumn.value + 1;
    const layer = selectedLayer.value + 1;
    const slot = selectedSlot.value + 1;
    void runTask(() => createCloseMagazineTaskApi({ deviceId: DEVICE_ID, column, layer, slot }));
  }

  /** 弹出抽片：任务执行成功后由 WebSocket 事件驱动动画 */
  function ejectTray() {
    const index = selectedDrive.value;
    void runTask(() => createEjectTrayTaskApi({ deviceId: DEVICE_ID, driveId: index + 1 }));
  }

  /** 收回抽片：任务执行成功后由 WebSocket 事件驱动动画 */
  function retractTray() {
    const index = selectedDrive.value;
    void runTask(() => createRetractTrayTaskApi({ deviceId: DEVICE_ID, driveId: index + 1 }));
  }

  function clearRobotFault() {
    void runTask(() => createClearRobotFaultTaskApi({ deviceId: DEVICE_ID }));
  }

  function clearDriveFault() {
    const index = selectedDrive.value;
    void runTask(() => createClearDriveFaultTaskApi({ deviceId: DEVICE_ID, driveId: index + 1 }));
  }

  // ── 机械手动作（全部走后端同步命令：成功才播本地动画） ──

  /** 机械手移动到指定盘匣（按列内顺序，最小步进＝1 个盘匣） */
  function moveArmToMagazine(index: number) {
    const layer = Math.floor(index / DRUM.MAGAZINES_PER_LAYER) + 1;
    const slot = (index % DRUM.MAGAZINES_PER_LAYER) + 1;
    void runTask(() => createMoveRobotArmTaskApi({ deviceId: DEVICE_ID, layer, slot }));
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

  /** 抓取当前列/层/匣/盘位的光盘（是否可抓由后端判断） */
  function pickDisc() {
    const column = selectedColumn.value + 1;
    const layer = selectedLayer.value + 1;
    const slot = selectedSlot.value + 1;
    const discIndex = selectedDisc.value + 1;
    void runTask(() => createPickDiscTaskApi({ deviceId: DEVICE_ID, column, layer, slot, discIndex }));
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
    const column = selectedColumn.value + 1;
    const layer = selectedLayer.value + 1;
    const slot = selectedSlot.value + 1;
    const discIndex = selectedDisc.value + 1;
    void runTask(() =>
      createMoveTaskApi({
        targetDriveId: selectedDrive.value + 1,
        column,
        layer,
        slot,
        discIndex
      })
    );
  }

  /** 向后交盘到选中光驱（携带盘片由后端解析） */
  function deliverToDrive() {
    void runTask(() =>
      createPlaceDiscTaskApi({
        deviceId: DEVICE_ID,
        targetType: "DRIVE",
        driveId: selectedDrive.value + 1
      })
    );
  }

  /** 开始刻录：只提交源位置与目标光驱，刻录进度由后端事件驱动 */
  function startBurn() {
    const column = selectedColumn.value + 1;
    const layer = selectedLayer.value + 1;
    const slot = selectedSlot.value + 1;
    const discIndex = selectedDisc.value + 1;
    void runTask(() =>
      createBurnTaskApi({
        targetDriveId: selectedDrive.value + 1,
        column,
        layer,
        slot,
        discIndex
      })
    );
  }

  /** 归还盘匣：后端按携带盘片的原位归还 */
  function returnDisc() {
    void runTask(() =>
      createPlaceDiscTaskApi({
        deviceId: DEVICE_ID,
        targetType: "SLOT"
      })
    );
  }

  /** 重置：只发送归位任务，界面状态由快照/事件校正 */
  function resetAll() {
    selectedColumn.value = 0;
    selectedMagazine.value = 0;
    selectedDrive.value = 0;
    void runTask(() => createHomeDrumTaskApi({ deviceId: DEVICE_ID }));
    void runTask(() => createHomeRobotArmTaskApi({ deviceId: DEVICE_ID }));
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
    deviceReady,
    deviceActivated,
    deviceModel,
    layout,
    refresh,
    applySnapshot,
    applyEvent,
    registerDevice,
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
    returnDisc,
    resetAll
  };
}
