<template>
  <div class="td">
    <header class="td-hdr">
      <div class="td-hdr-l">
        <h1 class="td-title">3D 光盘复制机模拟器</h1>
        <p class="td-sub">Netron HMS 2105 交互式可视化</p>
      </div>
      <div class="td-hdr-r">
        <button class="td-btn td-btn-gh" @click="resetAll">
          <svg
            width="14"
            height="14"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            stroke-width="2.2"
            stroke-linecap="round"
          >
            <path d="M1 4v6h6" />
            <path d="M23 20v-6h-6" />
            <path d="M20.49 9A9 9 0 0 0 5.64 5.64L1 10" />
            <path d="M22 14l-4.64 4.36A9 9 0 0 1 3.51 15" />
          </svg>
          重置
        </button>
      </div>
    </header>

    <div class="td-main">
      <div class="td-viewport" ref="viewportRef">
        <div v-if="!sceneReady" class="td-loading">
          <div class="td-spinner"></div>
          <span>加载 3D 场景...</span>
        </div>
      </div>

      <div class="td-panel">
        <div class="td-status">
          <div class="td-status-row">
            <span class="td-status-label">门</span>
            <span class="td-status-val" :class="doorOpen ? 'open' : 'closed'">{{ doorOpen ? "已打开" : "已关闭" }}</span>
          </div>
          <div class="td-status-row">
            <span class="td-status-label">机械臂</span>
            <span class="td-status-val" :class="armState">{{ armLabel }}</span>
          </div>
          <div class="td-status-row">
            <span class="td-status-label">光盘</span>
            <span class="td-status-val" :class="discLocation">{{ discLabel }}</span>
          </div>
          <div class="td-status-row">
            <span class="td-status-label">光驱</span>
            <span class="td-status-val" :class="burnState">{{ driveLabel }}</span>
          </div>
          <div class="td-status-row">
            <span class="td-status-label">状态</span>
            <span class="td-status-val" :class="burnState">{{ burnLabel }}</span>
          </div>
        </div>

        <div class="td-ctrls">
          <div class="td-ctrl-group">
            <span class="td-ctrl-title">机柜门</span>
            <div class="td-ctrl-btns">
              <button class="td-btn td-btn-ctrl td-btn-door" :disabled="doorAnimating" @click="toggleDoor">
                <svg
                  width="14"
                  height="14"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="2"
                  stroke-linecap="round"
                >
                  <rect x="3" y="3" width="18" height="18" rx="2" />
                  <line x1="3" y1="9" x2="3" y2="21" />
                  <path d="M9 3v18" />
                </svg>
                {{ doorOpen ? "关门" : "开门" }}
              </button>
            </div>
          </div>

          <div class="td-ctrl-group">
            <span class="td-ctrl-title">机械臂控制</span>
            <div class="td-ctrl-btns">
              <button class="td-btn td-btn-ctrl" :disabled="!canMoveArm() || currentDrive >= 3" @click="moveArmUp">
                <svg
                  width="14"
                  height="14"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="2"
                  stroke-linecap="round"
                >
                  <polyline points="17 11 12 6 7 11" />
                  <line x1="12" y1="18" x2="12" y2="6" />
                </svg>
                上移
              </button>
              <button class="td-btn td-btn-ctrl" :disabled="!canMoveArm() || currentDrive <= -1" @click="moveArmDown">
                <svg
                  width="14"
                  height="14"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="2"
                  stroke-linecap="round"
                >
                  <polyline points="7 13 12 18 17 13" />
                  <line x1="12" y1="6" x2="12" y2="18" />
                </svg>
                下移
              </button>
            </div>
          </div>

          <div class="td-ctrl-group">
            <span class="td-ctrl-title">光盘操作</span>
            <div class="td-ctrl-btns">
              <button class="td-btn td-btn-ctrl td-btn-disc" :disabled="!canGrabDisc()" @click="grabDisc">
                <svg
                  width="14"
                  height="14"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="2"
                  stroke-linecap="round"
                >
                  <circle cx="12" cy="12" r="10" />
                  <circle cx="12" cy="12" r="3" />
                </svg>
                抓取
              </button>
              <button class="td-btn td-btn-ctrl td-btn-disc" :disabled="!canReleaseDisc()" @click="releaseDisc">
                <svg
                  width="14"
                  height="14"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="2"
                  stroke-linecap="round"
                >
                  <polyline points="7 11 12 6 17 11" />
                  <line x1="12" y1="18" x2="12" y2="6" />
                  <line x1="4" y1="20" x2="20" y2="20" />
                </svg>
                释放
              </button>
            </div>
          </div>

          <div class="td-ctrl-group">
            <span class="td-ctrl-title">光驱选择</span>
            <div class="td-ctrl-btns">
              <button
                v-for="i in 4"
                :key="i"
                class="td-btn td-btn-ctrl td-btn-drive"
                :class="{ 'td-btn-active': selectedDrive === i - 1 }"
                @click="selectDrive(i - 1)"
              >
                Drive {{ i }}
              </button>
            </div>
          </div>

          <div class="td-ctrl-group">
            <span class="td-ctrl-title">光驱操作</span>
            <div class="td-ctrl-btns">
              <button class="td-btn td-btn-ctrl td-btn-disc" :disabled="!canLoadToDrive()" @click="loadDiscToDrive">
                <svg
                  width="14"
                  height="14"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="2"
                  stroke-linecap="round"
                >
                  <rect x="2" y="6" width="20" height="12" rx="2" />
                  <line x1="12" y1="10" x2="12" y2="14" />
                  <polyline points="10 12 12 14 14 12" />
                </svg>
                装入光驱
              </button>
              <button class="td-btn td-btn-ctrl td-btn-disc" :disabled="!canUnloadFromDrive()" @click="unloadDiscFromDrive">
                <svg
                  width="14"
                  height="14"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="2"
                  stroke-linecap="round"
                >
                  <rect x="2" y="6" width="20" height="12" rx="2" />
                  <line x1="12" y1="14" x2="12" y2="10" />
                  <polyline points="10 12 12 10 14 12" />
                </svg>
                取出光驱
              </button>
            </div>
          </div>

          <div class="td-ctrl-group">
            <span class="td-ctrl-title">刻录操作</span>
            <div class="td-ctrl-btns">
              <button class="td-btn td-btn-ctrl td-btn-burn" :disabled="!canBurn()" @click="startBurn">
                <svg
                  width="14"
                  height="14"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="2"
                  stroke-linecap="round"
                >
                  <circle cx="12" cy="12" r="5" />
                  <path d="M12 1v2" />
                  <path d="M12 21v2" />
                  <path d="M4.22 4.22l1.42 1.42" />
                  <path d="M18.36 18.36l1.42 1.42" />
                  <path d="M1 12h2" />
                  <path d="M21 12h2" />
                </svg>
                开始刻录
              </button>
            </div>
          </div>

          <div class="td-help">
            <span class="td-help-title">操作流程</span>
            <ul class="td-help-list">
              <li>鼠标拖拽旋转视角</li>
              <li>滚轮缩放</li>
              <li>1. 选择目标光驱</li>
              <li>2. 抓取光盘</li>
              <li>3. 装入光驱</li>
              <li>4. 开始刻录</li>
            </ul>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts" name="ThreeDrive">
import { ref, watch, computed } from "vue";
import { useDriveScene } from "./useDriveScene";
import { useDriveModel, type DriveModel } from "./useDriveModel";
import { useDriveAnimation } from "./useDriveAnimation";

const viewportRef = ref<HTMLElement | null>(null);
const sceneReady = ref(false);
const driveModel = ref<DriveModel | null>(null);

const { scene, isReady } = useDriveScene({ container: viewportRef });

const modelFactory = useDriveModel();
const modelInstance = modelFactory.build();
driveModel.value = modelFactory;

watch(isReady, ready => {
  if (ready) {
    scene.add(modelInstance);
    sceneReady.value = true;
  }
});

const {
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
  selectDrive,
  toggleDoor,
  resetAll,
  canMoveArm,
  canGrabDisc,
  canReleaseDisc,
  canLoadToDrive,
  canUnloadFromDrive,
  canBurn
} = useDriveAnimation(driveModel);

const armLabel = computed(() => {
  const map: Record<string, string> = {
    idle: currentDrive.value >= 0 ? `Drive ${currentDrive.value + 1}` : "盘匣位",
    moving: "移动中...",
    grabbing: "抓取中...",
    releasing: "释放中..."
  };
  return map[armState.value] || armState.value;
});

const discLabel = computed(() => {
  const map: Record<string, string> = {
    magazine: "盘匣",
    arm: "机械手",
    drive: `Drive ${currentDrive.value + 1}`
  };
  return map[discLocation.value] || discLocation.value;
});

const driveLabel = computed(() => {
  return `Drive ${selectedDrive.value + 1}`;
});

const burnLabel = computed(() => {
  const map: Record<string, string> = {
    idle: "空闲",
    burning: "刻录中...",
    done: "完成"
  };
  return map[burnState.value] || burnState.value;
});
</script>

<style scoped>
@import url("https://fonts.googleapis.com/css2?family=Instrument+Sans:wght@400;500;600;700&family=JetBrains+Mono:wght@400;500;600&display=swap");

.td {
  --c-bg: #6a6560;
  --c-s: #5a5550;
  --c-s2: #706860;
  --c-b: #807870;
  --c-b2: #908880;
  --c-t: #ffffff;
  --c-t2: #e0e0e0;
  --c-t3: #b0b0b0;
  --c-gold: #f0d060;
  --c-gs: rgba(240, 208, 96, 0.2);
  --c-grn: #80e090;
  --c-gs2: rgba(128, 224, 144, 0.2);
  --c-rd: #ff7070;
  --c-rs: rgba(255, 112, 112, 0.2);
  --c-amb: #e5a93a;
  --c-as: rgba(229, 169, 58, 0.15);
  --rad: 10px;
  --rad-s: 7px;

  font-family:
    "Instrument Sans",
    system-ui,
    -apple-system,
    sans-serif;
  color: var(--c-t);
  background: var(--c-bg);
  min-height: 100%;
  padding: 24px 28px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.td-hdr {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
}
.td-title {
  font-size: 19px;
  font-weight: 700;
  letter-spacing: -0.3px;
  margin: 0;
  line-height: 1.2;
}
.td-sub {
  font-size: 11px;
  color: var(--c-t3);
  font-weight: 500;
  letter-spacing: 0.4px;
  text-transform: uppercase;
  margin: 4px 0 0;
}

.td-main {
  display: grid;
  grid-template-columns: 1fr 280px;
  gap: 16px;
  flex: 1;
  min-height: 0;
}

.td-viewport {
  background: var(--c-s);
  border: 1px solid var(--c-b);
  border-radius: var(--rad);
  overflow: hidden;
  position: relative;
  min-height: 500px;
}
.td-viewport :deep(canvas) {
  display: block;
  width: 100% !important;
  height: 100% !important;
}
.td-loading {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  color: var(--c-t3);
  font-size: 13px;
}
.td-spinner {
  width: 32px;
  height: 32px;
  border: 3px solid var(--c-b);
  border-top-color: var(--c-gold);
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}
@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.td-panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.td-status {
  background: var(--c-s);
  border: 1px solid var(--c-b);
  border-radius: var(--rad);
  padding: 14px 16px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.td-status-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.td-status-label {
  font-size: 12px;
  font-weight: 600;
  color: var(--c-t3);
  text-transform: uppercase;
  letter-spacing: 0.4px;
}
.td-status-val {
  font-size: 12px;
  font-weight: 600;
  font-family: "JetBrains Mono", monospace;
  padding: 2px 8px;
  border-radius: 4px;
}
.td-status-val.idle,
.td-status-val.magazine {
  background: var(--c-gs2);
  color: var(--c-grn);
}
.td-status-val.drive,
.td-status-val.done {
  background: var(--c-gs);
  color: var(--c-gold);
}
.td-status-val.arm {
  background: var(--c-as);
  color: var(--c-amb);
}
.td-status-val.moving,
.td-status-val.grabbing,
.td-status-val.releasing {
  background: var(--c-as);
  color: var(--c-amb);
  animation: pulse 1s ease-in-out infinite;
}
.td-status-val.burning {
  background: var(--c-rs);
  color: var(--c-rd);
  animation: pulse 0.6s ease-in-out infinite;
}
@keyframes pulse {
  0%,
  100% {
    opacity: 1;
  }
  50% {
    opacity: 0.6;
  }
}

.td-ctrls {
  background: var(--c-s);
  border: 1px solid var(--c-b);
  border-radius: var(--rad);
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 16px;
  flex: 1;
}
.td-ctrl-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.td-ctrl-title {
  font-size: 10px;
  font-weight: 600;
  color: var(--c-t3);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}
.td-ctrl-btns {
  display: flex;
  gap: 8px;
}

.td-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 7px 15px;
  border-radius: var(--rad-s);
  border: 1px solid var(--c-b);
  background: var(--c-s2);
  color: var(--c-t);
  font-family: inherit;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.15s;
  white-space: nowrap;
  line-height: 1.4;
  outline: none;
}
.td-btn:hover {
  border-color: var(--c-b2);
  background: #35322e;
}
.td-btn:active {
  transform: scale(0.97);
}
.td-btn:disabled {
  opacity: 0.35;
  cursor: not-allowed;
  transform: none;
}
.td-btn-gh {
  background: transparent;
  border-color: transparent;
  color: var(--c-t2);
}
.td-btn-gh:hover {
  background: rgba(255, 255, 255, 0.06);
  color: var(--c-t);
}
.td-btn-ctrl {
  flex: 1;
  justify-content: center;
  padding: 10px 12px;
  font-size: 12px;
}
.td-btn-disc {
  background: var(--c-gs);
  color: var(--c-gold);
  border-color: transparent;
}
.td-btn-disc:hover:not(:disabled) {
  background: rgba(212, 184, 92, 0.25);
}
.td-btn-drive {
  background: var(--c-s2);
  font-size: 11px;
  padding: 8px 6px;
}
.td-btn-drive.td-btn-active {
  background: var(--c-gs);
  color: var(--c-gold);
  border-color: var(--c-gold);
}
.td-btn-burn {
  background: linear-gradient(135deg, var(--c-gs), rgba(229, 101, 90, 0.15));
  color: var(--c-gold);
  border-color: transparent;
}
.td-btn-burn:hover:not(:disabled) {
  background: linear-gradient(135deg, rgba(212, 184, 92, 0.25), rgba(229, 101, 90, 0.25));
  box-shadow: 0 2px 12px rgba(212, 184, 92, 0.25);
}
.td-btn-door {
  background: linear-gradient(135deg, rgba(100, 180, 255, 0.15), rgba(100, 180, 255, 0.08));
  color: #88ccff;
  border-color: transparent;
}
.td-btn-door:hover:not(:disabled) {
  background: linear-gradient(135deg, rgba(100, 180, 255, 0.25), rgba(100, 180, 255, 0.15));
  box-shadow: 0 2px 12px rgba(100, 180, 255, 0.25);
}

.td-help {
  margin-top: auto;
  padding: 12px;
  background: rgba(255, 255, 255, 0.04);
  border-radius: var(--rad-s);
  border: 1px solid var(--c-b);
}
.td-help-title {
  font-size: 10px;
  font-weight: 600;
  color: var(--c-t3);
  text-transform: uppercase;
  letter-spacing: 0.4px;
  display: block;
  margin-bottom: 8px;
}
.td-help-list {
  margin: 0;
  padding: 0 0 0 16px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.td-help-list li {
  font-size: 11px;
  color: var(--c-t2);
  line-height: 1.4;
}

@media (max-width: 900px) {
  .td-main {
    grid-template-columns: 1fr;
  }
  .td-viewport {
    min-height: 350px;
  }
  .td-panel {
    flex-direction: row;
    flex-wrap: wrap;
  }
  .td-status {
    flex: 1;
    min-width: 200px;
  }
  .td-ctrls {
    flex: 2;
    min-width: 280px;
  }
}
</style>
