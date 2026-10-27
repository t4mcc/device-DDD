<template>
  <div class="td">
    <header class="td-hdr">
      <div class="td-hdr-l">
        <h1 class="td-title">滚筒光盘库模拟器</h1>
        <p class="td-sub">6 列 × 15 层 × 5 盘匣 × 12 盘 · 固定机械手 Z 轴 · 后方光驱组</p>
      </div>
      <div class="td-hdr-r">
        <span class="td-net" :class="streamOpen ? 'on' : 'off'" :title="backendOnline ? 'HTTP 可用' : 'HTTP 不可用'">{{
          streamLabel
        }}</span>
        <button class="td-btn td-btn-gh" @click="refresh">刷新</button>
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

    <div v-if="errorMessage" class="td-error">{{ errorMessage }}</div>
    <div v-if="streamStatus !== 'open'" class="td-error">实时通道断开（已降级为手动刷新）</div>

    <div class="td-main">
      <div class="td-viewport" ref="viewportRef">
        <div v-if="!sceneReady" class="td-loading">
          <div class="td-spinner"></div>
          <span>加载 3D 场景...</span>
        </div>
        <div class="td-axis">
          <span class="td-axis-f">前方 滚筒</span>
          <span class="td-axis-b">后方 光驱</span>
        </div>
      </div>

      <div class="td-panel">
        <div class="td-status">
          <div class="td-status-row">
            <span class="td-status-label">型号</span>
            <span class="td-status-val drive">{{ deviceModel || "未注册" }}</span>
          </div>
          <div class="td-status-row">
            <span class="td-status-label">激活</span>
            <span class="td-status-val" :class="deviceActivated ? 'drive' : 'idle'">{{
              deviceActivated ? "已激活" : "未激活"
            }}</span>
          </div>
          <div class="td-status-row">
            <span class="td-status-label">滚筒</span>
            <span class="td-status-val" :class="drumState">{{
              drumState === "rotating" ? "旋转中..." : `第 ${selectedColumn + 1} 列`
            }}</span>
          </div>
          <div class="td-status-row">
            <span class="td-status-label">机械手</span>
            <span class="td-status-val" :class="armState">{{ armLabel }}</span>
          </div>
          <div class="td-status-row">
            <span class="td-status-label">目标盘匣</span>
            <span class="td-status-val drive">第 {{ selectedLayer + 1 }} 层 · 匣 {{ selectedSlot + 1 }}</span>
          </div>
          <div class="td-status-row">
            <span class="td-status-label">光盘</span>
            <span class="td-status-val" :class="discLocation">{{ discLabel }}</span>
          </div>
          <div class="td-status-row">
            <span class="td-status-label">光驱</span>
            <span class="td-status-val" :class="burnState">{{ trayOpen ? `${driveLabel} · 抽片弹出` : driveLabel }}</span>
          </div>
          <div class="td-status-row">
            <span class="td-status-label">盘匣</span>
            <span class="td-status-val" :class="magazineOpen ? 'drive' : 'idle'">{{ magazineOpen ? "已拉开" : "已关闭" }}</span>
          </div>
          <div class="td-status-row">
            <span class="td-status-label">状态</span>
            <span class="td-status-val" :class="burnState">{{ burnLabel }}</span>
          </div>
        </div>

        <div class="td-ctrls">
          <div class="td-ctrl-group">
            <span class="td-ctrl-title">设备列表</span>
            <div class="td-tabs">
              <button
                v-for="d in devices"
                :key="d.deviceId"
                class="td-tab"
                :class="{ 'td-tab-active': Number(d.deviceId) === deviceId }"
                @click="selectDevice(Number(d.deviceId))"
              >
                {{ d.deviceName || d.model || `设备-${d.deviceId}` }}
              </button>
              <span v-if="devices.length === 0" class="td-tabs-empty">暂无设备</span>
            </div>
            <div class="td-ctrl-btns">
              <button class="td-btn td-btn-ctrl td-btn-disc" @click="addDevice()">添加设备</button>
              <button class="td-btn td-btn-ctrl td-btn-disc" @click="deleteDevice()">删除设备</button>
            </div>
          </div>

          <div class="td-ctrl-group">
            <span class="td-ctrl-title">设备（型号由 PLC 返回，注册后开始）</span>
            <div class="td-ctrl-btns">
              <input v-model="deviceName" class="td-input" placeholder="设备名称" />
              <input v-model="deviceIp" class="td-input" placeholder="IP" />
              <input v-model.number="devicePort" class="td-input" placeholder="端口" />
              <button class="td-btn td-btn-ctrl td-btn-disc" @click="registerDevice(deviceId, deviceName, deviceIp, devicePort)">
                {{ deviceReady ? "重新注册" : "注册设备" }}
              </button>
              <button class="td-btn td-btn-ctrl td-btn-burn" @click="activateDevice">
                {{ deviceActivated ? "已激活" : "激活设备" }}
              </button>
            </div>
          </div>

          <div class="td-ctrl-group">
            <span class="td-ctrl-title">滚筒旋转对位（列）</span>
            <div class="td-ctrl-btns">
              <button
                v-for="c in layout.columns"
                :key="c"
                class="td-btn td-btn-ctrl td-btn-col"
                :class="{ 'td-btn-active': selectedColumn === c - 1 }"
                @click="rotateToColumn(c - 1)"
              >
                Col {{ c }}
              </button>
            </div>
          </div>

          <div class="td-ctrl-group">
            <span class="td-ctrl-title">机械手 Z 轴（盘匣 / 层）</span>
            <div class="td-ctrl-btns">
              <button class="td-btn td-btn-ctrl" @click="moveArmToMagazine(selectedMagazine - 1)">上移</button>
              <div class="td-layer-box">{{ selectedMagazine + 1 }} / {{ magazineCount }}</div>
              <button class="td-btn td-btn-ctrl" @click="moveArmToMagazine(selectedMagazine + 1)">下移</button>
            </div>
            <div class="td-ctrl-btns">
              <button class="td-btn td-btn-ctrl" @click="moveArmByLayer(-1)">上移一层</button>
              <button class="td-btn td-btn-ctrl" @click="moveArmByLayer(1)">下移一层</button>
            </div>
          </div>

          <div class="td-ctrl-group">
            <span class="td-ctrl-title">盘位（匣内第几张光盘）</span>
            <div class="td-ctrl-btns">
              <button
                v-for="d in discCount"
                :key="d"
                class="td-btn td-btn-ctrl td-btn-slot"
                :class="{ 'td-btn-active': selectedDisc === d - 1 }"
                @click="selectDisc(d - 1)"
              >
                {{ d }}
              </button>
            </div>
          </div>

          <div class="td-ctrl-group">
            <span class="td-ctrl-title">取盘</span>
            <div class="td-ctrl-btns">
              <button class="td-btn td-btn-ctrl td-btn-disc" @click="pickDisc">抓取到机械手</button>
            </div>
          </div>

          <div class="td-ctrl-group">
            <span class="td-ctrl-title">光驱选择</span>
            <div class="td-ctrl-btns">
              <button
                v-for="i in layout.drives"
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
            <span class="td-ctrl-title">一键移盘 / 交盘 / 刻录 / 还盘</span>
            <div class="td-ctrl-btns">
              <button class="td-btn td-btn-ctrl td-btn-disc" @click="moveDiscToDrive">一键移盘</button>
              <button class="td-btn td-btn-ctrl td-btn-disc" @click="deliverToDrive">向后交盘</button>
              <button class="td-btn td-btn-ctrl td-btn-burn" @click="startBurn">开始刻录</button>
              <button class="td-btn td-btn-ctrl td-btn-disc" @click="returnDisc">归还盘匣</button>
            </div>
          </div>

          <div class="td-ctrl-group">
            <span class="td-ctrl-title">维护 / 复位（后端）</span>
            <div class="td-ctrl-btns">
              <button class="td-btn td-btn-ctrl" @click="homeDrum">转筒归位</button>
              <button class="td-btn td-btn-ctrl" @click="homeRobotArm">机械手归位</button>
              <button class="td-btn td-btn-ctrl" @click="openMagazine">拉开盘匣</button>
              <button class="td-btn td-btn-ctrl" @click="closeMagazine">关闭盘匣</button>
              <button class="td-btn td-btn-ctrl" @click="ejectTray">弹出抽片</button>
              <button class="td-btn td-btn-ctrl" @click="retractTray">收回抽片</button>
              <button class="td-btn td-btn-ctrl" @click="clearRobotFault">清机械手故障</button>
              <button class="td-btn td-btn-ctrl" @click="clearDriveFault">清光驱故障</button>
            </div>
          </div>

          <div class="td-help">
            <span class="td-help-title">操作流程</span>
            <ul class="td-help-list">
              <li>鼠标拖拽旋转视角 / 滚轮缩放</li>
              <li>1. 选列 → 滚筒旋转对位</li>
              <li>2. 选层 → 机械手 Z 轴移动</li>
              <li>3. 一键移盘（盘匣 → 光驱）或抓取 → 向后交盘 → 刻录</li>
              <li>4. 归还盘匣（逆向动作）</li>
            </ul>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts" name="ThreeDrum">
import { ref, watch, computed, onMounted, onBeforeUnmount } from "vue";
import { useDrumScene } from "./useDrumScene";
import { useDrumModel, type DrumModel } from "./useDrumModel";
import { useDrumAnimation } from "./useDrumAnimation";
import { DeviceStreamClient, type DeviceStreamStatus } from "@/api/ws/deviceStream";

const viewportRef = ref<HTMLElement | null>(null);
const sceneReady = ref(false);
const drumModel = ref<DrumModel | null>(null);
const deviceId = ref(1);
const deviceName = ref("");
const deviceIp = ref("127.0.0.1");
const devicePort = ref(9000);

const { scene, isReady } = useDrumScene({ container: viewportRef });

const modelFactory = useDrumModel();
const modelInstance = modelFactory.build();
drumModel.value = modelFactory;

watch(isReady, ready => {
  if (ready) {
    scene.add(modelInstance);
    sceneReady.value = true;
    void refresh();
  }
});

let stream: DeviceStreamClient | undefined;
const {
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
  trayOpen,
  magazineOpen,
  errorMessage,
  backendOnline,
  deviceReady,
  deviceActivated,
  deviceModel,
  layout,
  devices,
  refresh,
  selectDevice,
  createDevice,
  deleteDevice,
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
} = useDrumAnimation(drumModel, { deviceId, onNeedSnapshot: () => stream?.resync() });

/** 实时通道状态（设备运动由推送驱动，页面不再轮询） */
const streamStatus = ref<DeviceStreamStatus>("closed");
const streamOpen = computed(() => streamStatus.value === "open");
const streamLabel = computed(() =>
  streamStatus.value === "open" ? "实时已连接" : streamStatus.value === "connecting" ? "实时重连中" : "实时通道断开"
);

function connectStream(id: number) {
  stream?.close();
  stream = undefined;
  if (!id) return;
  stream = new DeviceStreamClient({
    onStatus: status => {
      streamStatus.value = status;
      if (status === "open") backendOnline.value = true;
    },
    onSnapshot: payload => applySnapshot(payload),
    onEvent: (event, payload) => applyEvent(event, payload),
    onError: message => {
      errorMessage.value = message;
    }
  });
  stream.connect(id);
}

function addDevice() {
  void createDevice(deviceName.value, deviceIp.value, devicePort.value);
}

onMounted(() => {
  connectStream(deviceId.value);
});
watch(deviceId, id => connectStream(id));
onBeforeUnmount(() => {
  stream?.close();
  stream = undefined;
});

const armLabel = computed(() => {
  const map: Record<string, string> = {
    idle: `第 ${selectedLayer.value + 1} 层 · 匣 ${selectedSlot.value + 1}`,
    moving: "移动中...",
    grabbing: "抓取中...",
    releasing: "放盘中..."
  };
  return map[armState.value] || armState.value;
});

const discLabel = computed(() => {
  const map: Record<string, string> = {
    magazine: `盘匣 (Col${selectedColumn.value + 1} L${selectedLayer.value + 1} 匣${selectedSlot.value + 1} 盘${selectedDisc.value + 1})`,
    arm: "机械手",
    drive: `Drive ${selectedDrive.value + 1}`
  };
  return map[discLocation.value] || discLocation.value;
});

const driveLabel = computed(() => `Drive ${selectedDrive.value + 1}`);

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
  box-sizing: border-box;
  height: 100%;
  min-height: 0;
  overflow: hidden;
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
.td-hdr-r {
  display: flex;
  align-items: center;
  gap: 10px;
}
.td-net {
  font-size: 11px;
  font-weight: 600;
  padding: 3px 8px;
  border-radius: 4px;
}
.td-net.on {
  background: var(--c-gs2);
  color: var(--c-grn);
}
.td-net.off {
  background: var(--c-rs);
  color: var(--c-rd);
}
.td-error {
  background: var(--c-rs);
  color: var(--c-rd);
  border: 1px solid var(--c-rd);
  border-radius: var(--rad-s);
  padding: 8px 12px;
  font-size: 12px;
  font-weight: 600;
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
  grid-template-columns: 1fr 300px;
  gap: 16px;
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

.td-viewport {
  background: var(--c-s);
  border: 1px solid var(--c-b);
  border-radius: var(--rad);
  overflow: hidden;
  position: relative;
  min-height: 0;
  height: 100%;
}
.td-viewport :deep(canvas) {
  display: block;
}
.td-axis {
  position: absolute;
  left: 12px;
  right: 12px;
  bottom: 10px;
  display: flex;
  justify-content: space-between;
  font-size: 11px;
  color: var(--c-t3);
  letter-spacing: 0.4px;
  pointer-events: none;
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
  min-height: 0;
  height: 100%;
  overflow-y: auto;
  overflow-x: hidden;
  padding-right: 4px;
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
.td-status-val.moving,
.td-status-val.grabbing,
.td-status-val.releasing,
.td-status-val.rotating {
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
  flex-wrap: wrap;
}

.td-tabs {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
  align-items: center;
  min-height: 32px;
}
.td-tab {
  padding: 6px 12px;
  border-radius: var(--rad-s) var(--rad-s) 0 0;
  border: 1px solid var(--c-b);
  border-bottom-color: transparent;
  background: var(--c-s2);
  color: var(--c-t2);
  font-family: inherit;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.15s;
}
.td-tab:hover {
  color: var(--c-t);
  border-color: var(--c-b2);
}
.td-tab-active {
  background: var(--c-gs);
  color: var(--c-gold);
  border-color: var(--c-gold);
}
.td-tabs-empty {
  font-size: 11px;
  color: var(--c-t3);
}

.td-input {
  flex: 1;
  min-width: 60px;
  padding: 8px 10px;
  border-radius: var(--rad-s);
  border: 1px solid var(--c-b);
  background: var(--c-s2);
  color: var(--c-t);
  font-family: inherit;
  font-size: 12px;
  outline: none;
}
.td-input:focus {
  border-color: var(--c-gold);
}
.td-layer-box {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  font-family: "JetBrains Mono", monospace;
  font-size: 12px;
  font-weight: 600;
  color: var(--c-gold);
  background: var(--c-s2);
  border-radius: var(--rad-s);
  min-width: 64px;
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
.td-btn:hover:not(:disabled) {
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
.td-btn-col {
  flex: 0 0 auto;
  min-width: 54px;
  padding: 8px 6px;
  font-size: 11px;
}
.td-btn-drive {
  flex: 0 0 auto;
  min-width: 62px;
  padding: 8px 6px;
  font-size: 11px;
}
.td-btn-slot {
  flex: 0 0 auto;
  min-width: 30px;
  padding: 6px 0;
  font-size: 11px;
  font-family: "JetBrains Mono", monospace;
}
.td-btn-active {
  background: var(--c-gs) !important;
  color: var(--c-gold) !important;
  border-color: var(--c-gold) !important;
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
  .td {
    height: auto;
    overflow: visible;
  }
  .td-main {
    grid-template-columns: 1fr;
    overflow: visible;
  }
  .td-viewport {
    height: 360px;
    min-height: 360px;
  }
  .td-panel {
    height: auto;
    overflow: visible;
  }
}
</style>
