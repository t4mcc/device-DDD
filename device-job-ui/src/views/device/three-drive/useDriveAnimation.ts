import { ref, type Ref } from "vue";
import type { DriveModel } from "./useDriveModel";

export type TrayState = "closed" | "opening" | "open" | "closing";
export type DiscState = "none" | "inserting" | "inside" | "ejecting";
export type BurnState = "idle" | "burning" | "done";

export function useDriveAnimation(model: Ref<DriveModel | null>) {
  const trayState = ref<TrayState>("closed");
  const discState = ref<DiscState>("none");
  const burnState = ref<BurnState>("idle");

  let animationId = 0;
  let burnAngle = 0;

  // Easing functions
  function easeInOutCubic(t: number): number {
    return t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
  }

  function easeOutBack(t: number): number {
    const c1 = 1.70158;
    const c3 = c1 + 1;
    return 1 + c3 * Math.pow(t - 1, 3) + c1 * Math.pow(t - 1, 2);
  }

  function easeInBack(t: number): number {
    const c1 = 1.70158;
    const c3 = c1 + 1;
    return c3 * t * t * t - c1 * t * t;
  }

  // Animation helper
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

  function openTray() {
    if (!model.value || trayState.value !== "closed") return;
    trayState.value = "opening";

    // If disc is inside, eject it first
    if (discState.value === "inside") {
      discState.value = "ejecting";
      const startDiscY = model.value.getDiscPosition().y;
      const startDiscZ = model.value.getDiscPosition().z;

      animate(
        400,
        p => {
          const ep = easeInBack(p);
          model.value!.setDiscPosition(0, startDiscY + ep * 2.5, startDiscZ + ep * 6);
        },
        () => {
          model.value!.setDiscVisible(false);
          discState.value = "none";
          continueOpenTray();
        }
      );
    } else {
      continueOpenTray();
    }
  }

  function continueOpenTray() {
    if (!model.value) return;
    const startZ = model.value.getTrayPosition();

    animate(
      600,
      p => {
        const ep = easeOutBack(p);
        model.value!.setTrayPosition(startZ + ep * 12);
      },
      () => {
        trayState.value = "open";
      }
    );
  }

  function closeTray() {
    if (!model.value || trayState.value !== "open") return;
    trayState.value = "closing";
    const startZ = model.value.getTrayPosition();

    animate(
      500,
      p => {
        const ep = easeInOutCubic(p);
        model.value!.setTrayPosition(startZ - ep * 12);
      },
      () => {
        trayState.value = "closed";
      }
    );
  }

  function insertDisc() {
    if (!model.value || discState.value !== "none" || trayState.value !== "open") return;
    discState.value = "inserting";
    model.value.setDiscVisible(true);
    model.value.setDiscPosition(0, 4, 12);

    const targetY = 0.15;

    animate(
      700,
      p => {
        const ep = easeOutBack(p);
        model.value!.setDiscPosition(0, 4 - ep * (4 - targetY), 12 - ep * 12);
      },
      () => {
        discState.value = "inside";
      }
    );
  }

  function ejectDisc() {
    if (!model.value || discState.value !== "inside") return;
    if (trayState.value !== "open") {
      openTray();
      setTimeout(() => ejectDisc(), 700);
      return;
    }
    discState.value = "ejecting";
    const startY = model.value.getDiscPosition().y;
    const startZ = model.value.getDiscPosition().z;

    animate(
      500,
      p => {
        const ep = easeInBack(p);
        model.value!.setDiscPosition(0, startY + ep * 3.5, startZ + ep * 10);
      },
      () => {
        model.value!.setDiscVisible(false);
        model.value!.setDiscPosition(0, 3, 0);
        discState.value = "none";
      }
    );
  }

  function startBurn() {
    if (!model.value || burnState.value === "burning") return;
    if (discState.value !== "inside" || trayState.value !== "closed") return;

    burnState.value = "burning";
    model.value.setLedColor(0xd9992a, 1.2);
    burnAngle = 0;

    function burnLoop() {
      if (burnState.value !== "burning" || !model.value) return;
      burnAngle += 0.15;
      model.value.rotateDisc(burnAngle);

      // Pulsing LED
      const pulse = 0.8 + Math.sin(burnAngle * 3) * 0.4;
      model.value.setLedColor(0xd9992a, pulse);

      animationId = requestAnimationFrame(burnLoop);
    }
    burnLoop();

    // Auto finish after 4 seconds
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
    model.value.rotateDisc(0);

    setTimeout(() => {
      burnState.value = "idle";
    }, 1500);
  }

  function resetAll() {
    if (!model.value) return;
    cancelAnimationFrame(animationId);
    trayState.value = "closed";
    discState.value = "none";
    burnState.value = "idle";
    model.value.setTrayPosition(0);
    model.value.setDiscVisible(false);
    model.value.setDiscPosition(0, 3, 0);
    model.value.setLedColor(0x5ab06a, 0.8);
    model.value.rotateDisc(0);
  }

  const canOpen = () => trayState.value === "closed" && burnState.value !== "burning";
  const canClose = () => trayState.value === "open";
  const canInsert = () => trayState.value === "open" && discState.value === "none";
  const canEject = () => trayState.value === "open" && discState.value === "inside" && burnState.value !== "burning";
  const canBurn = () => trayState.value === "closed" && discState.value === "inside" && burnState.value === "idle";

  return {
    trayState,
    discState,
    burnState,
    openTray,
    closeTray,
    insertDisc,
    ejectDisc,
    startBurn,
    stopBurn,
    resetAll,
    canOpen,
    canClose,
    canInsert,
    canEject,
    canBurn
  };
}
