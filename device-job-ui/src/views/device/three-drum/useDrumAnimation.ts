import { ref, reactive, type Ref } from "vue";
import type { DrumModel, DrumLayout } from "./useDrumModel";
import { DRUM, drumAngleForColumn, driveY, layerY } from "./useDrumModel";
import {
  clearDriveFaultApi,
  clearRobotFaultApi,
  closeMagazineApi,
  ejectTrayApi,
  homeDrumApi,
  homeRobotArmApi,
  openMagazineApi,
  queryDeviceStatusApi,
  registerDeviceApi,
  retractTrayApi,
  rotateDrumApi
} from "@/api/modules/deviceControl";
import { createBurnTaskApi } from "@/api/modules/taskControl";

export type DrumState = "idle" | "rotating";
export type ArmState = "idle" | "moving" | "grabbing" | "releasing";
export type DiscLocation = "magazine" | "arm" | "drive";
export type BurnState = "idle" | "burning" | "done";

const DRUM_REACH = 0.7;
const DRIVE_REACH = -2.0;
const DISC_ON_ARM_Z = 0.2;

// 演示约定：单设备/单机械手；光驱ID = 序号(1基)；盘匣ID 默认 1
const DEVICE_ID = 1;
const ROBOT_ID = 1;
const MAGAZINE_ID = 1;
const BUSINESS_SOURCE = "UI-DEMO";

export function useDrumAnimation(model: Ref<DrumModel | null>) {
  const drumState = ref<DrumState>("idle");
  const armState = ref<ArmState>("idle");
  const discLocation = ref<DiscLocation>("magazine");
  const burnState = ref<BurnState>("idle");
  const selectedColumn = ref(0);
  const selectedLayer = ref(0);
  const selectedDrive = ref(0);
  const loadedDrives = ref<number[]>([]);

  // 后端交互态
  const loading = ref(false);
  const errorMessage = ref("");
  const backendOnline = ref(false);
  const deviceReady = ref(false);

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

  let animationId = 0;
  let burnAngle = 0;

  function easeInOutCubic(t: number): number {
    return t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
  }

  function tween(duration: number, onUpdate: (p: number) => void, onComplete?: () => void) {
    const start = performance.now();
    function tick() {
      const progress = Math.min((performance.now() - start) / duration, 1);
      onUpdate(progress);
      if (progress < 1) {
        animationId = requestAnimationFrame(tick);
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
        model.value.setMagazineHighlight(c, l, false);
      }
    }
    if (discLocation.value === "magazine") {
      model.value.setMagazineHighlight(selectedColumn.value, selectedLayer.value, true);
    }
  }

  /** 统一后端调用包装：命令成功 → 回调（播放动画/更新显示）；失败 → 提示，不播放动画 */
  async function run(action: () => Promise<unknown>, after?: () => void) {
    if (loading.value) return;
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

  /** 从后端查询并同步状态（设备综合状态已含转筒对位列 + 光驱/机械手/盘匣） */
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
      deviceReady.value = true;
      if (status.layout) {
        model.value.configure(status.layout as DrumLayout);
        syncLayout();
      }
      if (typeof status.currentColumn === "number") {
        selectedColumn.value = status.currentColumn;
        model.value.setDrumAngle(drumAngleForColumn(status.currentColumn));
        refreshHighlight();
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
    } catch (e: unknown) {
      const err = e as { msg?: string; message?: string };
      errorMessage.value = err?.msg || err?.message || "查询失败";
      backendOnline.value = false;
    } finally {
      loading.value = false;
    }
  }

  /** 注册设备（演示从「添加设备」开始）；返回完整设备信息，按其布局渲染 */
  async function registerDevice(deviceId: number, ip: string, port: number, driveCount?: number) {
    if (loading.value) return;
    loading.value = true;
    errorMessage.value = "";
    try {
      const status = await registerDeviceApi({ deviceId, ip, port, driveCount, seedResources: true });
      backendOnline.value = true;
      if (status && model.value) {
        model.value.configure(status.layout as DrumLayout);
        syncLayout();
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

  function applyArmHome() {
    if (!model.value) return;
    selectedLayer.value = 0;
    armState.value = "moving";
    const start = model.value.getArmY();
    const target = layerY(0);
    tween(
      500,
      p => {
        model.value!.setArmY(start + (target - start) * easeInOutCubic(p));
      },
      () => {
        armState.value = "idle";
        refreshHighlight();
      }
    );
  }

  // ── 机构控制（调后端） ──

  function rotateToColumn(column: number) {
    if (!canRotate()) return;
    void run(
      () => rotateDrumApi({ deviceId: DEVICE_ID, column }),
      () => applyRotate(column)
    );
  }

  function homeDrum() {
    if (!canRotate()) return;
    void run(
      () => homeDrumApi({ deviceId: DEVICE_ID }),
      () => applyRotate(0)
    );
  }

  function homeRobotArm() {
    if (armState.value !== "idle" || discLocation.value === "arm") return;
    void run(
      () => homeRobotArmApi({ deviceId: DEVICE_ID, robotId: ROBOT_ID }),
      () => applyArmHome()
    );
  }

  function openMagazine() {
    void run(() => openMagazineApi({ deviceId: DEVICE_ID, magazineId: MAGAZINE_ID }));
  }

  function closeMagazine() {
    void run(() => closeMagazineApi({ deviceId: DEVICE_ID, magazineId: MAGAZINE_ID }));
  }

  function ejectTray() {
    void run(() => ejectTrayApi({ deviceId: DEVICE_ID, driveId: selectedDrive.value + 1 }));
  }

  function retractTray() {
    void run(() => retractTrayApi({ deviceId: DEVICE_ID, driveId: selectedDrive.value + 1 }));
  }

  function clearRobotFault() {
    void run(() => clearRobotFaultApi({ deviceId: DEVICE_ID, robotId: ROBOT_ID }));
  }

  function clearDriveFault() {
    void run(() => clearDriveFaultApi({ deviceId: DEVICE_ID, driveId: selectedDrive.value + 1 }));
  }

  // ── 机械手动作（本地物理步骤；完整业务链由任务命令驱动） ──

  function moveArmToLayer(layer: number) {
    if (!model.value || armState.value !== "idle" || drumState.value !== "idle") return;
    if (discLocation.value === "arm" || loading.value) return;

    selectedLayer.value = layer;
    armState.value = "moving";
    const start = model.value.getArmY();
    const target = layerY(layer);

    tween(
      500,
      p => {
        model.value!.setArmY(start + (target - start) * easeInOutCubic(p));
      },
      () => {
        armState.value = "idle";
        refreshHighlight();
      }
    );
  }

  function pickDisc() {
    if (!model.value || armState.value !== "idle" || drumState.value !== "idle") return;
    if (discLocation.value !== "magazine" || loading.value) return;
    const aligned = Math.abs(model.value.getDrumAngle() - drumAngleForColumn(selectedColumn.value)) < 0.01;
    if (!aligned) return;

    armState.value = "grabbing";
    model.value.setGripperOpen(true);

    tween(
      350,
      p => model.value!.setGripperExtended(DRUM_REACH * easeInOutCubic(p)),
      () => {
        model.value!.setGripperOpen(false);
        setTimeout(() => {
          if (!model.value) return;
          model.value.setDiscVisible(true);
          model.value.setDiscPosition(0, model.value.getArmY(), DRUM_REACH);
          tween(
            350,
            p => model.value!.setGripperExtended(DRUM_REACH * (1 - easeInOutCubic(p))),
            () => {
              model.value!.setDiscPosition(0, model.value!.getArmY(), DISC_ON_ARM_Z);
              discLocation.value = "arm";
              armState.value = "idle";
              refreshHighlight();
            }
          );
        }, 200);
      }
    );
  }

  function selectDrive(index: number) {
    if (armState.value !== "idle") return;
    selectedDrive.value = index;
  }

  function deliverToDrive() {
    if (!model.value || armState.value !== "idle" || discLocation.value !== "arm" || loading.value) return;

    armState.value = "moving";
    const startY = model.value.getArmY();
    const targetY = driveY(selectedDrive.value);

    tween(
      650,
      p => {
        const y = startY + (targetY - startY) * easeInOutCubic(p);
        model.value!.setArmY(y);
        model.value!.setDiscPosition(0, y, DISC_ON_ARM_Z);
      },
      () => {
        model.value!.setGripperOpen(true);
        tween(
          350,
          p => model.value!.setGripperExtended(DRIVE_REACH * easeInOutCubic(p)),
          () => {
            model.value!.setDiscVisible(false);
            tween(
              350,
              p => model.value!.setGripperExtended(DRIVE_REACH * (1 - easeInOutCubic(p))),
              () => {
                if (!model.value) return;
                model.value.setGripperOpen(false);
                discLocation.value = "drive";
                if (!loadedDrives.value.includes(selectedDrive.value)) {
                  loadedDrives.value = [...loadedDrives.value, selectedDrive.value];
                }
                model.value.setDiscVisible(true);
                model.value.setDiscPosition(0, driveY(selectedDrive.value), model.value.drumCenterZ - 6.4);
                armState.value = "idle";
              }
            );
          }
        );
      }
    );
  }

  function applyBurnAnimation() {
    if (!model.value) return;
    burnState.value = "burning";
    burnAngle = 0;
    function loop() {
      if (burnState.value !== "burning" || !model.value) return;
      burnAngle += 0.15;
      const pulse = 0.8 + Math.sin(burnAngle * 3) * 0.4;
      model.value.setDriveLed(selectedDrive.value, 0xd9992a, pulse);
      animationId = requestAnimationFrame(loop);
    }
    loop();
    setTimeout(() => {
      if (burnState.value !== "burning" || !model.value) return;
      burnState.value = "done";
      cancelAnimationFrame(animationId);
      model.value.setDriveLed(selectedDrive.value, 0x5ab06a, 0.9);
      setTimeout(() => {
        burnState.value = "idle";
      }, 1200);
    }, 4000);
  }

  /** 开始刻录：创建刻录任务（后端 Saga 驱动真实动作链），成功后再播本地动画 */
  function startBurn() {
    if (!canBurn()) return;
    void run(
      () => createBurnTaskApi({ businessSource: BUSINESS_SOURCE, targetDriveId: selectedDrive.value + 1 }),
      () => applyBurnAnimation()
    );
  }

  function returnDisc() {
    if (!model.value || armState.value !== "idle" || discLocation.value !== "drive" || loading.value) return;
    if (burnState.value === "burning") return;

    armState.value = "moving";
    const startY = model.value.getArmY();
    const driveTargetY = driveY(selectedDrive.value);

    tween(
      450,
      p => model.value!.setArmY(startY + (driveTargetY - startY) * easeInOutCubic(p)),
      () => {
        model.value!.setGripperOpen(true);
        tween(
          350,
          p => model.value!.setGripperExtended(DRIVE_REACH * easeInOutCubic(p)),
          () => {
            model.value!.setGripperOpen(false);
            setTimeout(() => {
              if (!model.value) return;
              model.value.setDiscVisible(true);
              model.value.setDiscPosition(0, driveTargetY, DRIVE_REACH);
              tween(
                350,
                p => model.value!.setGripperExtended(DRIVE_REACH * (1 - easeInOutCubic(p))),
                () => {
                  if (!model.value) return;
                  model.value.setDriveLed(selectedDrive.value, 0x333333, 0);
                  loadedDrives.value = loadedDrives.value.filter(i => i !== selectedDrive.value);
                  moveArmBackToMagazine();
                }
              );
            }, 200);
          }
        );
      }
    );
  }

  function moveArmBackToMagazine() {
    if (!model.value) return;
    const startY = model.value.getArmY();
    const targetY = layerY(selectedLayer.value);
    tween(
      650,
      p => {
        const y = startY + (targetY - startY) * easeInOutCubic(p);
        model.value!.setArmY(y);
        model.value!.setDiscPosition(0, y, DISC_ON_ARM_Z);
      },
      () => {
        if (!model.value) return;
        const targetAngle = drumAngleForColumn(selectedColumn.value);
        if (Math.abs(model.value.getDrumAngle() - targetAngle) > 0.01) {
          drumState.value = "rotating";
          const a0 = model.value.getDrumAngle();
          tween(
            600,
            p => model.value!.setDrumAngle(a0 + (targetAngle - a0) * easeInOutCubic(p)),
            () => {
              drumState.value = "idle";
              placeIntoMagazine();
            }
          );
        } else {
          placeIntoMagazine();
        }
      }
    );
  }

  function placeIntoMagazine() {
    if (!model.value) return;
    model.value.setGripperOpen(true);
    tween(
      350,
      p => model.value!.setGripperExtended(DRUM_REACH * easeInOutCubic(p)),
      () => {
        model.value!.setDiscVisible(false);
        tween(
          350,
          p => model.value!.setGripperExtended(DRUM_REACH * (1 - easeInOutCubic(p))),
          () => {
            if (!model.value) return;
            model.value.setGripperOpen(false);
            discLocation.value = "magazine";
            armState.value = "idle";
            refreshHighlight();
          }
        );
      }
    );
  }

  /** 重置：先让后端机构归位，再复位本地视图 */
  function resetAll() {
    if (!model.value) return;
    cancelAnimationFrame(animationId);
    drumState.value = "idle";
    armState.value = "idle";
    discLocation.value = "magazine";
    burnState.value = "idle";
    selectedColumn.value = 0;
    selectedLayer.value = 0;
    selectedDrive.value = 0;
    loadedDrives.value = [];

    model.value.setDrumAngle(drumAngleForColumn(0));
    model.value.setArmY(layerY(0));
    model.value.setGripperExtended(0);
    model.value.setGripperOpen(false);
    model.value.setDiscVisible(false);
    for (let i = 0; i < DRUM.DRIVES; i++) {
      model.value.setDriveLed(i, 0x333333, 0);
    }
    refreshHighlight();

    void run(() => homeDrumApi({ deviceId: DEVICE_ID }));
    void run(() => homeRobotArmApi({ deviceId: DEVICE_ID, robotId: ROBOT_ID }));
  }

  const canRotate = () =>
    !loading.value && drumState.value === "idle" && armState.value === "idle" && discLocation.value !== "arm";
  const canMoveArm = () =>
    !loading.value && armState.value === "idle" && drumState.value === "idle" && discLocation.value !== "arm";
  const canPick = () =>
    !loading.value &&
    armState.value === "idle" &&
    drumState.value === "idle" &&
    discLocation.value === "magazine" &&
    !!model.value &&
    Math.abs(model.value.getDrumAngle() - drumAngleForColumn(selectedColumn.value)) < 0.01;
  const canDeliver = () => !loading.value && armState.value === "idle" && discLocation.value === "arm";
  const canBurn = () =>
    !loading.value && armState.value === "idle" && discLocation.value === "drive" && burnState.value === "idle";
  const canReturn = () =>
    !loading.value && armState.value === "idle" && discLocation.value === "drive" && burnState.value !== "burning";

  return {
    drumState,
    armState,
    discLocation,
    burnState,
    selectedColumn,
    selectedLayer,
    selectedDrive,
    loadedDrives,
    loading,
    errorMessage,
    backendOnline,
    deviceReady,
    layout,
    refresh,
    registerDevice,
    rotateToColumn,
    homeDrum,
    homeRobotArm,
    openMagazine,
    closeMagazine,
    ejectTray,
    retractTray,
    clearRobotFault,
    clearDriveFault,
    moveArmToLayer,
    pickDisc,
    selectDrive,
    deliverToDrive,
    startBurn,
    returnDisc,
    resetAll,
    canRotate,
    canMoveArm,
    canPick,
    canDeliver,
    canBurn,
    canReturn
  };
}
