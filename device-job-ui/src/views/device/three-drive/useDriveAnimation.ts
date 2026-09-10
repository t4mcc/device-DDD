import { ref, type Ref } from "vue";
import type { DriveModel } from "./useDriveModel";
import { DRIVE_POSITIONS } from "./useDriveModel";

export type ArmState = "idle" | "moving" | "grabbing" | "releasing";
export type DiscLocation = "magazine" | "arm" | "drive";
export type BurnState = "idle" | "burning" | "done";

const MAGAZINE_Y = -3;

export function useDriveAnimation(model: Ref<DriveModel | null>) {
  const armState = ref<ArmState>("idle");
  const selectedDrive = ref(0);
  const discLocation = ref<DiscLocation>("magazine");
  const currentDrive = ref(-1);
  const burnState = ref<BurnState>("idle");
  const doorOpen = ref(false);
  const doorAnimating = ref(false);

  let animationId = 0;
  let burnAngle = 0;

  function easeInOutCubic(t: number): number {
    return t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
  }

  function animate(duration: number, onUpdate: (progress: number) => void, onComplete?: () => void) {
    const startTime = performance.now();
    function tick() {
      const elapsed = performance.now() - startTime;
      const progress = Math.min(elapsed / duration, 1);
      onUpdate(progress);
      if (progress < 1) {
        animationId = requestAnimationFrame(tick);
      } else {
        onComplete?.();
      }
    }
    tick();
  }

  function moveArmUp() {
    if (!model.value || armState.value !== "idle") return;
    if (currentDrive.value >= 3) return;
    currentDrive.value++;
    armState.value = "moving";

    const startY = model.value.getArmY();
    const targetY = DRIVE_POSITIONS[currentDrive.value].y;

    animate(
      500,
      p => {
        const ep = easeInOutCubic(p);
        model.value!.setArmY(startY + (targetY - startY) * ep);
      },
      () => {
        armState.value = "idle";
      }
    );
  }

  function moveArmDown() {
    if (!model.value || armState.value !== "idle") return;
    if (currentDrive.value <= -1) return;

    armState.value = "moving";
    const startY = model.value.getArmY();
    const targetY = currentDrive.value <= 0 ? MAGAZINE_Y : DRIVE_POSITIONS[currentDrive.value - 1].y;

    if (currentDrive.value > 0) {
      currentDrive.value--;
    } else {
      currentDrive.value = -1;
    }

    animate(
      500,
      p => {
        const ep = easeInOutCubic(p);
        model.value!.setArmY(startY + (targetY - startY) * ep);
      },
      () => {
        armState.value = "idle";
      }
    );
  }

  function grabDisc() {
    if (!model.value || armState.value !== "idle") return;
    if (discLocation.value !== "magazine") return;

    armState.value = "grabbing";

    model.value.setArmExtended(true);
    model.value.setGripperOpen(true);

    setTimeout(() => {
      if (!model.value) return;
      model.value.setGripperOpen(false);

      setTimeout(() => {
        if (!model.value) return;
        model.value.setArmExtended(false);

        setTimeout(() => {
          if (!model.value) return;
          model.value.setDiscVisible(true);
          const armY = model.value.getArmY();
          model.value.setDiscPosition(-1.5, armY, 1.5);

          discLocation.value = "arm";
          armState.value = "idle";
        }, 300);
      }, 300);
    }, 300);
  }

  function releaseDisc() {
    if (!model.value || armState.value !== "idle") return;
    if (discLocation.value !== "arm") return;

    armState.value = "releasing";

    const armY = model.value.getArmY();
    model.value.setDiscPosition(-1.5, armY, 1.5);
    model.value.setArmExtended(true);

    setTimeout(() => {
      if (!model.value) return;
      model.value.setGripperOpen(true);

      setTimeout(() => {
        if (!model.value) return;
        model.value.setDiscVisible(false);
        model.value.setArmExtended(false);

        setTimeout(() => {
          if (!model.value) return;
          model.value.setGripperOpen(false);
          discLocation.value = "magazine";
          armState.value = "idle";
        }, 300);
      }, 300);
    }, 300);
  }

  function loadDiscToDrive() {
    if (!model.value || armState.value !== "idle") return;
    if (discLocation.value !== "arm") return;

    armState.value = "moving";
    const targetY = DRIVE_POSITIONS[selectedDrive.value].y;
    const startY = model.value.getArmY();

    animate(
      600,
      p => {
        const ep = easeInOutCubic(p);
        const y = startY + (targetY - startY) * ep;
        model.value!.setArmY(y);
        model.value!.setDiscPosition(-1.5, y, 1.5);
      },
      () => {
        if (!model.value) return;
        model.value.setArmExtended(true);

        setTimeout(() => {
          if (!model.value) return;
          model.value.setGripperOpen(true);

          setTimeout(() => {
            if (!model.value) return;
            model.value.setDiscVisible(false);
            model.value.setArmExtended(false);
            model.value.setGripperOpen(false);

            discLocation.value = "drive";
            currentDrive.value = selectedDrive.value;
            armState.value = "idle";
          }, 300);
        }, 300);
      }
    );
  }

  function unloadDiscFromDrive() {
    if (!model.value || armState.value !== "idle") return;
    if (discLocation.value !== "drive") return;

    armState.value = "moving";
    const targetY = DRIVE_POSITIONS[currentDrive.value].y;
    const startY = model.value.getArmY();

    animate(
      400,
      p => {
        const ep = easeInOutCubic(p);
        model.value!.setArmY(startY + (targetY - startY) * ep);
      },
      () => {
        if (!model.value) return;
        model.value.setArmExtended(true);

        setTimeout(() => {
          if (!model.value) return;
          model.value.setDiscVisible(true);
          const armY = model.value.getArmY();
          model.value.setDiscPosition(-1.5, armY, 1.5);
          model.value.setGripperOpen(true);

          setTimeout(() => {
            if (!model.value) return;
            model.value.setArmExtended(false);

            setTimeout(() => {
              if (!model.value) return;
              model.value.setGripperOpen(false);
              discLocation.value = "arm";
              armState.value = "idle";
            }, 300);
          }, 300);
        }, 300);
      }
    );
  }

  function startBurn() {
    if (!model.value || burnState.value === "burning") return;
    if (discLocation.value !== "drive") return;

    burnState.value = "burning";
    model.value.setLedColor(0xd9992a, 1.2);
    model.value.setDriveLed(currentDrive.value, 0xd9992a, 1.2);
    burnAngle = 0;

    function burnLoop() {
      if (burnState.value !== "burning" || !model.value) return;
      burnAngle += 0.15;
      const pulse = 0.8 + Math.sin(burnAngle * 3) * 0.4;
      model.value.setLedColor(0xd9992a, pulse);
      model.value.setDriveLed(currentDrive.value, 0xd9992a, pulse);
      animationId = requestAnimationFrame(burnLoop);
    }
    burnLoop();

    setTimeout(() => {
      if (burnState.value === "burning") {
        stopBurn();
      }
    }, 4000);
  }

  function stopBurn() {
    if (!model.value) return;
    burnState.value = "done";
    cancelAnimationFrame(animationId);
    model.value.setLedColor(0x5ab06a, 0.8);
    model.value.setDriveLed(currentDrive.value, 0x5ab06a, 0.8);

    setTimeout(() => {
      burnState.value = "idle";
    }, 1500);
  }

  function selectDrive(index: number) {
    if (armState.value !== "idle") return;
    selectedDrive.value = index;
  }

  function toggleDoor() {
    if (!model.value || doorAnimating.value) return;
    doorAnimating.value = true;

    const startAngle = model.value.getDoorAngle();
    const targetAngle = doorOpen.value ? 0 : Math.PI / 2;

    animate(
      800,
      p => {
        const ep = easeInOutCubic(p);
        model.value!.setDoorAngle(startAngle + (targetAngle - startAngle) * ep);
      },
      () => {
        doorOpen.value = !doorOpen.value;
        doorAnimating.value = false;
      }
    );
  }

  function resetAll() {
    if (!model.value) return;
    cancelAnimationFrame(animationId);
    armState.value = "idle";
    selectedDrive.value = 0;
    discLocation.value = "magazine";
    currentDrive.value = -1;
    burnState.value = "idle";
    doorOpen.value = false;
    doorAnimating.value = false;
    model.value.setArmY(MAGAZINE_Y);
    model.value.setArmExtended(false);
    model.value.setGripperOpen(false);
    model.value.setDiscVisible(false);
    model.value.setDoorAngle(0);
    model.value.setLedColor(0x5ab06a, 0.8);
    for (let i = 0; i < 4; i++) {
      model.value.setDriveLed(i, 0x333333, 0);
    }
  }

  const canMoveArm = () => armState.value === "idle" && burnState.value !== "burning";
  const canGrabDisc = () => armState.value === "idle" && discLocation.value === "magazine";
  const canReleaseDisc = () => armState.value === "idle" && discLocation.value === "arm";
  const canLoadToDrive = () => armState.value === "idle" && discLocation.value === "arm";
  const canUnloadFromDrive = () => armState.value === "idle" && discLocation.value === "drive" && burnState.value !== "burning";
  const canBurn = () => armState.value === "idle" && discLocation.value === "drive" && burnState.value === "idle";

  return {
    armState,
    selectedDrive,
    discLocation,
    currentDrive,
    burnState,
    doorOpen,
    doorAnimating,
    moveArmUp,
    moveArmDown,
    grabDisc,
    releaseDisc,
    loadDiscToDrive,
    unloadDiscFromDrive,
    startBurn,
    stopBurn,
    selectDrive,
    toggleDoor,
    resetAll,
    canMoveArm,
    canGrabDisc,
    canReleaseDisc,
    canLoadToDrive,
    canUnloadFromDrive,
    canBurn
  };
}
