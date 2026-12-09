<template>
  <Teleport to="body">
    <div v-if="visible" class="resource-overlay" @click.self="close">
      <aside class="resource-drawer">
        <header class="drawer-head">
          <div>
            <h2>{{ title }}</h2>
            <p>{{ device.name }}</p>
          </div>
          <button class="drawer-close" @click="close">×</button>
        </header>

        <div class="drawer-body">
          <template v-if="magazine">
            <div class="detail-grid">
              <div>
                <span>盘匣ID</span><strong>{{ magazine.id }}</strong>
              </div>
              <div>
                <span>位置</span><strong>{{ magazine.label }}</strong>
              </div>
              <div>
                <span>开合</span><strong>{{ magazine.open ? "已拉开" : "已关闭" }}</strong>
              </div>
              <div>
                <span>占用</span><strong>{{ magazine.occupied }} / {{ magazine.total }}</strong>
              </div>
            </div>
            <div class="drawer-actions">
              <button class="action-btn" :disabled="disabled" @click="openMagazine">拉开盘匣</button>
              <button class="action-btn" :disabled="disabled" @click="closeMagazine">关闭盘匣</button>
            </div>
          </template>

          <template v-else-if="drive">
            <div class="detail-grid">
              <div>
                <span>光驱ID</span><strong>{{ drive.id }}</strong>
              </div>
              <div>
                <span>状态</span><strong>{{ drive.status }}</strong>
              </div>
              <div>
                <span>当前光盘</span><strong>{{ drive.discId ?? "-" }}</strong>
              </div>
              <div>
                <span>托盘</span><strong>{{ drive.trayState }}</strong>
              </div>
            </div>
            <div class="drawer-actions">
              <button class="action-btn" :disabled="disabled" @click="ejectTray">弹出托盘</button>
              <button class="action-btn" :disabled="disabled" @click="retractTray">收回托盘</button>
              <button class="action-btn" :disabled="disabled" @click="clearDriveFault">清除故障</button>
              <button class="action-btn" :disabled="disabled" @click="returnDriveDisc">一键还盘</button>
            </div>
          </template>

          <template v-else-if="robot">
            <div class="detail-grid">
              <div>
                <span>状态</span><strong>{{ robot.status }}</strong>
              </div>
              <div>
                <span>携带光盘</span><strong>{{ robot.carryingDiscId ?? "空手" }}</strong>
              </div>
            </div>
            <div class="form-row">
              <label>层<input v-model.number="robotLayer" type="number" min="1" /></label>
              <label>槽<input v-model.number="robotSlot" type="number" min="1" /></label>
            </div>
            <div class="drawer-actions">
              <button class="action-btn" :disabled="disabled" @click="moveRobot">移动到槽位</button>
              <button class="action-btn" :disabled="disabled" @click="homeRobot">机械手归位</button>
              <button class="action-btn" :disabled="disabled" @click="clearRobotFault">清除故障</button>
            </div>
            <div class="form-row">
              <label>光盘ID<input v-model.number="robotDiscId" type="number" min="1" /></label>
              <label>光驱ID<input v-model.number="robotDriveId" type="number" min="1" /></label>
            </div>
            <div class="drawer-actions">
              <button class="action-btn" :disabled="disabled || !robotDiscId" @click="pickDisc">抓取光盘</button>
              <button class="action-btn" :disabled="disabled || !robotDiscId" @click="placeDisc">放盘到光驱</button>
            </div>
          </template>

          <template v-else-if="disc">
            <div class="detail-grid">
              <div>
                <span>光盘ID</span><strong>{{ disc.id }}</strong>
              </div>
              <div>
                <span>编码</span><strong>{{ disc.code }}</strong>
              </div>
              <div>
                <span>型号</span><strong>{{ disc.model }}</strong>
              </div>
              <div>
                <span>位置</span><strong>{{ disc.location }}</strong>
              </div>
            </div>
            <div class="side-list">
              <div v-for="side in disc.sides" :key="side.id" class="side-row">
                <span>{{ side.side }} 面</span>
                <span>{{ side.status }}</span>
                <span>{{ formatBytes(side.usedCapacity) }} / {{ formatBytes(side.usableCapacity) }}</span>
              </div>
            </div>
            <div class="drawer-actions">
              <button class="action-btn" :disabled="disabled" @click="createBurn">刻录</button>
              <button class="action-btn" :disabled="disabled" @click="createScan">扫描</button>
              <button class="action-btn" :disabled="disabled" @click="createMigrate">回迁</button>
            </div>
          </template>

          <div v-else class="drawer-empty">未选择资源</div>
        </div>
      </aside>
    </div>
  </Teleport>
</template>

<script setup lang="ts">
import { computed, ref } from "vue";
import { ElMessage } from "element-plus";
import {
  createBurnTaskApi,
  createClearDriveFaultTaskApi,
  createClearRobotFaultTaskApi,
  createCloseMagazineTaskApi,
  createEjectTrayTaskApi,
  createHomeRobotArmTaskApi,
  createMigrateTaskApi,
  createMoveRobotArmTaskApi,
  createOpenMagazineTaskApi,
  createPickDiscTaskApi,
  createPlaceDiscTaskApi,
  createRetractTrayTaskApi,
  createReturnDriveDiscTaskApi,
  createScanTaskApi
} from "@/api/modules/taskControl";
import type { DevicePageModel, ResourceSelection } from "../types";

const props = defineProps<{
  visible: boolean;
  device: DevicePageModel;
  selection: ResourceSelection | null;
}>();

const emit = defineEmits<{
  "update:visible": [boolean];
  refresh: [];
}>();

const busy = ref(false);
const robotLayer = ref(1);
const robotSlot = ref(1);
const robotDiscId = ref<number | null>(null);
const robotDriveId = ref<number | null>(null);

const magazine = computed(() =>
  props.selection?.kind === "magazine" ? (props.device.magazines.find(item => item.id === props.selection?.id) ?? null) : null
);
const drive = computed(() =>
  props.selection?.kind === "drive" ? (props.device.drives.find(item => item.id === props.selection?.id) ?? null) : null
);
const robot = computed(() => (props.selection?.kind === "robot" ? props.device.robot : null));
const disc = computed(() =>
  props.selection?.kind === "disc" ? (props.device.discs.find(item => item.id === props.selection?.id) ?? null) : null
);

const title = computed(() => {
  if (magazine.value) return "盘匣详情";
  if (drive.value) return "光驱详情";
  if (robot.value) return "机械手详情";
  if (disc.value) return "光盘详情";
  return "资源详情";
});

const disabled = computed(() => busy.value || !props.device.activated);

function close() {
  emit("update:visible", false);
}

async function run(action: () => Promise<unknown>, success: string) {
  busy.value = true;
  try {
    await action();
    ElMessage.success(success);
    emit("refresh");
  } catch (error: any) {
    ElMessage.error(error?.msg || error?.message || "操作失败");
  } finally {
    busy.value = false;
  }
}

function openMagazine() {
  if (!magazine.value) return;
  void run(
    () =>
      createOpenMagazineTaskApi({
        deviceId: props.device.id,
        magazineId: magazine.value!.id
      }),
    "已创建拉开盘匣任务"
  );
}

function closeMagazine() {
  if (!magazine.value) return;
  void run(
    () =>
      createCloseMagazineTaskApi({
        deviceId: props.device.id,
        magazineId: magazine.value!.id
      }),
    "已创建关闭盘匣任务"
  );
}

function ejectTray() {
  if (!drive.value) return;
  void run(
    () =>
      createEjectTrayTaskApi({
        deviceId: props.device.id,
        driveId: drive.value!.id
      }),
    "已创建弹出托盘任务"
  );
}

function retractTray() {
  if (!drive.value) return;
  void run(
    () =>
      createRetractTrayTaskApi({
        deviceId: props.device.id,
        driveId: drive.value!.id
      }),
    "已创建收回托盘任务"
  );
}

function clearDriveFault() {
  if (!drive.value) return;
  void run(
    () =>
      createClearDriveFaultTaskApi({
        deviceId: props.device.id,
        driveId: drive.value!.id
      }),
    "已创建清除光驱故障任务"
  );
}

function returnDriveDisc() {
  if (!drive.value) return;
  void run(() => createReturnDriveDiscTaskApi({ driveId: drive.value!.id }), "已创建还盘任务");
}

function moveRobot() {
  void run(
    () =>
      createMoveRobotArmTaskApi({
        deviceId: props.device.id,
        layer: robotLayer.value,
        slot: robotSlot.value
      }),
    "已创建机械手移动任务"
  );
}

function homeRobot() {
  void run(() => createHomeRobotArmTaskApi({ deviceId: props.device.id }), "已创建机械手归位任务");
}

function clearRobotFault() {
  void run(() => createClearRobotFaultTaskApi({ deviceId: props.device.id }), "已创建清除机械手故障任务");
}

function pickDisc() {
  if (!robotDiscId.value) return;
  void run(
    () =>
      createPickDiscTaskApi({
        deviceId: props.device.id,
        discId: robotDiscId.value ?? undefined
      }),
    "已创建抓盘任务"
  );
}

function placeDisc() {
  if (!robotDiscId.value) return;
  void run(
    () =>
      createPlaceDiscTaskApi({
        deviceId: props.device.id,
        discId: robotDiscId.value ?? undefined,
        driveId: robotDriveId.value ?? undefined
      }),
    "已创建放盘任务"
  );
}

function createBurn() {
  if (!disc.value) return;
  void run(() => createBurnTaskApi({ discId: disc.value!.id }), "已创建刻录任务");
}

function createScan() {
  if (!disc.value) return;
  void run(() => createScanTaskApi({ discId: disc.value!.id }), "已创建扫描任务");
}

function createMigrate() {
  if (!disc.value) return;
  void run(() => createMigrateTaskApi({ discId: disc.value!.id }), "已创建回迁任务");
}

function formatBytes(value: number) {
  if (!value) return "0 B";
  const units = ["B", "KB", "MB", "GB", "TB"];
  let size = value;
  let unit = 0;
  while (size >= 1024 && unit < units.length - 1) {
    size /= 1024;
    unit += 1;
  }
  return `${size.toFixed(unit === 0 ? 0 : 1)} ${units[unit]}`;
}
</script>

<style scoped>
.resource-overlay {
  position: fixed;
  inset: 0;
  z-index: 1000;
  background: rgba(0, 0, 0, 0.35);
  display: flex;
  justify-content: flex-end;
}
.resource-drawer {
  width: 420px;
  max-width: 92vw;
  height: 100%;
  background: var(--next-bg-main-color, #fff);
  border-left: 1px solid var(--el-border-color-lighter, #ebeef5);
  display: flex;
  flex-direction: column;
  box-shadow: -12px 0 30px rgba(0, 0, 0, 0.12);
}
.drawer-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 16px 18px;
  border-bottom: 1px solid var(--el-border-color-lighter, #ebeef5);
}
.drawer-head h2 {
  margin: 0;
  font-size: 16px;
  color: var(--el-text-color-primary, #303133);
}
.drawer-head p {
  margin: 4px 0 0;
  font-size: 12px;
  color: var(--el-text-color-secondary, #909399);
}
.drawer-close {
  border: none;
  background: transparent;
  font-size: 22px;
  line-height: 1;
  color: var(--el-text-color-secondary, #909399);
  cursor: pointer;
}
.drawer-body {
  padding: 16px 18px;
  overflow-y: auto;
}
.detail-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 9px;
  margin-bottom: 14px;
}
.detail-grid div {
  display: flex;
  flex-direction: column;
  gap: 3px;
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  border-radius: 7px;
  padding: 8px 10px;
  background: var(--el-fill-color-lighter, #fafafa);
}
.detail-grid span {
  font-size: 11px;
  color: var(--el-text-color-secondary, #909399);
}
.detail-grid strong {
  font-size: 13px;
  color: var(--el-text-color-primary, #303133);
}
.drawer-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 14px;
}
.action-btn {
  border: 1px solid var(--el-border-color, #dcdfe6);
  background: var(--el-fill-color-blank, #fff);
  color: var(--el-text-color-regular, #606266);
  border-radius: 6px;
  padding: 7px 12px;
  font-size: 12px;
  cursor: pointer;
}
.action-btn:hover:not(:disabled) {
  border-color: var(--el-color-primary, #409eff);
  color: var(--el-color-primary, #409eff);
}
.action-btn:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}
.form-row {
  display: flex;
  gap: 10px;
  margin-bottom: 10px;
}
.form-row label {
  display: flex;
  flex-direction: column;
  gap: 4px;
  font-size: 11px;
  color: var(--el-text-color-secondary, #909399);
}
.form-row input {
  border: 1px solid var(--el-border-color, #dcdfe6);
  border-radius: 5px;
  padding: 6px 8px;
  font-size: 12px;
  color: var(--el-text-color-primary, #303133);
  background: var(--el-fill-color-blank, #fff);
}
.side-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-bottom: 14px;
}
.side-row {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  border-radius: 6px;
  padding: 7px 9px;
  font-size: 12px;
  color: var(--el-text-color-regular, #606266);
}
.drawer-empty {
  color: var(--el-text-color-secondary, #909399);
  font-size: 13px;
}
</style>
