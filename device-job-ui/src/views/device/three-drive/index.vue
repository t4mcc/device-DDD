<template>
  <div class="td">
    <header class="td-hdr">
      <div class="td-hdr-l">
        <h1 class="td-title">3D 刻录机模拟器</h1>
        <p class="td-sub">交互式光驱三维可视化</p>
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
        <!-- Status -->
        <div class="td-status">
          <div class="td-status-row">
            <span class="td-status-label">托盘</span>
            <span class="td-status-val" :class="trayState">{{ trayLabel }}</span>
          </div>
          <div class="td-status-row">
            <span class="td-status-label">光盘</span>
            <span class="td-status-val" :class="discState">{{ discLabel }}</span>
          </div>
          <div class="td-status-row">
            <span class="td-status-label">状态</span>
            <span class="td-status-val" :class="burnState">{{ burnLabel }}</span>
          </div>
        </div>

        <!-- Controls -->
        <div class="td-ctrls">
          <div class="td-ctrl-group">
            <span class="td-ctrl-title">托盘控制</span>
            <div class="td-ctrl-btns">
              <button class="td-btn td-btn-ctrl" :disabled="!canOpen()" @click="openTray">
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
                打开
              </button>
              <button class="td-btn td-btn-ctrl" :disabled="!canClose()" @click="closeTray">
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
                关闭
              </button>
            </div>
          </div>

          <div class="td-ctrl-group">
            <span class="td-ctrl-title">光盘操作</span>
            <div class="td-ctrl-btns">
              <button class="td-btn td-btn-ctrl td-btn-disc" :disabled="!canInsert()" @click="insertDisc">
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
                放入
              </button>
              <button class="td-btn td-btn-ctrl td-btn-disc" :disabled="!canEject()" @click="ejectDisc">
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
                取出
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

          <!-- Help -->
          <div class="td-help">
            <span class="td-help-title">操作提示</span>
            <ul class="td-help-list">
              <li>鼠标拖拽旋转视角</li>
              <li>滚轮缩放</li>
              <li>先打开托盘再放入光盘</li>
              <li>关闭托盘后才能刻录</li>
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

// Scene
const { scene, isReady } = useDriveScene({ container: viewportRef });

// Model
const modelFactory = useDriveModel();
const modelInstance = modelFactory.build();
driveModel.value = modelFactory;

// Add model to scene
watch(isReady, ready => {
  if (ready) {
    scene.add(modelInstance);
    sceneReady.value = true;
  }
});

// Animation
const {
  trayState,
  discState,
  burnState,
  openTray,
  closeTray,
  insertDisc,
  ejectDisc,
  startBurn,
  resetAll,
  canOpen,
  canClose,
  canInsert,
  canEject,
  canBurn
} = useDriveAnimation(driveModel);

// Labels
const trayLabel = computed(() => {
  const map: Record<string, string> = { closed: "已关闭", opening: "打开中...", open: "已打开", closing: "关闭中..." };
  return map[trayState.value] || trayState.value;
});

const discLabel = computed(() => {
  const map: Record<string, string> = { none: "无", inserting: "放入中...", inside: "已放入", ejecting: "取出中..." };
  return map[discState.value] || discState.value;
});

const burnLabel = computed(() => {
  const map: Record<string, string> = { idle: "空闲", burning: "刻录中...", done: "完成" };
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

/* Header */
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

/* Main layout */
.td-main {
  display: grid;
  grid-template-columns: 1fr 280px;
  gap: 16px;
  flex: 1;
  min-height: 0;
}

/* Viewport */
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

/* Panel */
.td-panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

/* Status */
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
.td-status-val.closed,
.td-status-val.none,
.td-status-val.idle {
  background: var(--c-gs2);
  color: var(--c-grn);
}
.td-status-val.open,
.td-status-val.inside,
.td-status-val.done {
  background: var(--c-gs);
  color: var(--c-gold);
}
.td-status-val.opening,
.td-status-val.closing,
.td-status-val.inserting,
.td-status-val.ejecting {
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

/* Controls */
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

/* Buttons */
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
.td-btn-burn {
  background: linear-gradient(135deg, var(--c-gs), rgba(229, 101, 90, 0.15));
  color: var(--c-gold);
  border-color: transparent;
}
.td-btn-burn:hover:not(:disabled) {
  background: linear-gradient(135deg, rgba(212, 184, 92, 0.25), rgba(229, 101, 90, 0.25));
  box-shadow: 0 2px 12px rgba(212, 184, 92, 0.25);
}

/* Help */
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

/* Responsive */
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
