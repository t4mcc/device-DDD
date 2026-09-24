import { ref, type Ref } from "vue";
import type { DrumModel } from "./useDrumModel";
import { DRUM, drumAngleForColumn, driveY, layerY } from "./useDrumModel";

export type DrumState = "idle" | "rotating";
export type ArmState = "idle" | "moving" | "grabbing" | "releasing";
export type DiscLocation = "magazine" | "arm" | "drive";
export type BurnState = "idle" | "burning" | "done";

const DRUM_REACH = 0.7;
const DRIVE_REACH = -2.0;
const DISC_ON_ARM_Z = 0.2;

export function useDrumAnimation(model: Ref<DrumModel | null>) {
  const drumState = ref<DrumState>("idle");
  const armState = ref<ArmState>("idle");
  const discLocation = ref<DiscLocation>("magazine");
  const burnState = ref<BurnState>("idle");
  const selectedColumn = ref(0);
  const selectedLayer = ref(0);
  const selectedDrive = ref(0);
  const loadedDrives = ref<number[]>([]);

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

  function rotateToColumn(column: number) {
    if (!model.value || drumState.value !== "idle" || armState.value !== "idle") return;
    if (discLocation.value === "arm") return;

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

  function moveArmToLayer(layer: number) {
    if (!model.value || armState.value !== "idle" || drumState.value !== "idle") return;
    if (discLocation.value === "arm") return;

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
    if (discLocation.value !== "magazine") return;
    // 需滚筒已对准所选列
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
    if (!model.value || armState.value !== "idle" || discLocation.value !== "arm") return;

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

  function startBurn() {
    if (!model.value || burnState.value === "burning") return;
    if (discLocation.value !== "drive") return;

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

  function returnDisc() {
    if (!model.value || armState.value !== "idle" || discLocation.value !== "drive") return;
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
        // 若滚筒未对准所选列，先转到位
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
  }

  const canRotate = () => drumState.value === "idle" && armState.value === "idle" && discLocation.value !== "arm";
  const canMoveArm = () => armState.value === "idle" && drumState.value === "idle" && discLocation.value !== "arm";
  const canPick = () =>
    armState.value === "idle" &&
    drumState.value === "idle" &&
    discLocation.value === "magazine" &&
    !!model.value &&
    Math.abs(model.value.getDrumAngle() - drumAngleForColumn(selectedColumn.value)) < 0.01;
  const canDeliver = () => armState.value === "idle" && discLocation.value === "arm";
  const canBurn = () => armState.value === "idle" && discLocation.value === "drive" && burnState.value === "idle";
  const canReturn = () => armState.value === "idle" && discLocation.value === "drive" && burnState.value !== "burning";

  return {
    drumState,
    armState,
    discLocation,
    burnState,
    selectedColumn,
    selectedLayer,
    selectedDrive,
    loadedDrives,
    rotateToColumn,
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
