<template>
  <el-dialog v-model="visible" class="magazine-dialog" width="92vw" align-center append-to-body>
    <template #header>
      <div class="dialog-head">
        <div class="dialog-identity">
          <span class="dialog-badge">M{{ pad(magazine?.globalIndex) }}</span>
          <div class="dialog-title">
            <span class="dialog-heading">
              盘匣 {{ pad(magazine?.indexInLayer) }}
              <span class="fact-state" :class="{ 'is-off': !magazine?.open }">
                {{ magazine?.open ? "已拉开" : "已关闭" }}
              </span>
            </span>
            <span class="dialog-subtitle">
              {{ deviceName }} · 第 {{ magazine?.column ?? "-" }} 列 / 第 {{ magazine?.layer ?? "-" }} 层
            </span>
            <dl class="magazine-facts">
              <div class="fact">
                <dt>槽位数</dt>
                <dd>{{ facts.total }}</dd>
              </div>
              <div class="fact">
                <dt>在库光盘数</dt>
                <dd>{{ facts.occupied }}</dd>
              </div>
              <div class="fact">
                <dt>空槽位数</dt>
                <dd>{{ facts.empty }}</dd>
              </div>
              <div class="fact">
                <dt>全局序号</dt>
                <dd>M{{ pad(magazine?.globalIndex) }}</dd>
              </div>
            </dl>
          </div>
        </div>
        <div class="dialog-actions">
          <span class="dialog-selected">
            {{ selectedSlot?.disc ? `已选槽位 ${pad(selectedSlot.position)} · ${selectedSlot.disc.code}` : "点击槽位选择光盘" }}
          </span>
          <el-button :disabled="disabled" @click="openMagazine">拉开盘匣</el-button>
          <el-button :disabled="disabled" @click="closeMagazine">关闭盘匣</el-button>
          <span class="action-divider"></span>
          <el-button :disabled="disabled || !selectedSlot?.disc" @click="createBurn">刻录</el-button>
          <el-button :disabled="disabled || !selectedSlot?.disc" @click="createScan">扫描</el-button>
          <el-button :disabled="disabled || !selectedSlot?.disc" @click="createMigrate">回迁</el-button>
        </div>
      </div>
    </template>

    <div v-if="loading" v-loading="true" class="dialog-body dialog-body--loading"></div>
    <div v-else-if="error" class="dialog-body">
      <el-empty :description="error" :image-size="72">
        <el-button @click="loadSlots">重试</el-button>
      </el-empty>
    </div>
    <div v-else-if="slots.length" class="dialog-body">
      <div class="slot-grid">
        <button
          v-for="slot in slots"
          :key="slot.position"
          type="button"
          class="slot-card"
          :class="{
            'is-occupied': slot.disc != null,
            'is-selected': selectedSlot?.position === slot.position
          }"
          @click="selectSlot(slot)"
        >
          <div class="slot-head">
            <span class="slot-code">槽位 {{ pad(slot.position) }}</span>
            <span class="slot-state" :class="{ 'is-on': slot.disc != null }">
              {{ slot.disc ? "占用" : "空" }}
            </span>
          </div>

          <template v-if="slot.disc">
            <span class="disc-code">{{ slot.disc.code }}</span>
            <span class="disc-model">{{ slot.disc.model || "未确认型号" }}</span>
            <div v-if="slot.disc.sides.length" class="disc-sides">
              <div v-for="side in slot.disc.sides" :key="side.id" class="disc-face">
                <img class="platter" :src="discFace" alt="" />
                <span class="face-side">{{ side.side }} 面</span>
                <span class="face-status">{{ sideStatusLabel(side.status) }}</span>
                <span class="face-capacity"> {{ formatBytes(side.usedCapacity) }} / {{ formatBytes(side.usableCapacity) }} </span>
              </div>
            </div>
            <div v-else class="disc-pending">规格待确认</div>
          </template>

          <div v-else class="slot-empty">
            <span class="empty-platter"></span>
            <span class="empty-title">空槽位</span>
            <span class="empty-hint">尚未存放光盘</span>
          </div>
        </button>
      </div>
    </div>
    <el-empty v-else description="该盘匣没有槽位" :image-size="48" />
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, ref, watch } from "vue";
import { ElMessage } from "element-plus";
import discFace from "@/assets/images/disc-face.svg";
import { queryMagazineSlotsApi } from "@/api/modules/deviceControl";
import {
  createBurnTaskApi,
  createCloseMagazineTaskApi,
  createMigrateTaskApi,
  createOpenMagazineTaskApi,
  createScanTaskApi
} from "@/api/modules/taskControl";
import { toSlots } from "../mapper";
import type { MagazineView, SlotView } from "../types";

const props = defineProps<{
  visible: boolean;
  deviceId: number;
  deviceName: string;
  activated: boolean;
  magazine: MagazineView | null;
}>();

const emit = defineEmits<{
  "update:visible": [boolean];
  refresh: [];
}>();

const visible = computed({
  get: () => props.visible,
  set: (value: boolean) => emit("update:visible", value)
});

const slots = ref<SlotView[]>([]);
const loading = ref(false);
const error = ref("");
const selectedSlot = ref<SlotView | null>(null);
const busy = ref(false);
let requestSeq = 0;

const disabled = computed(() => busy.value || !props.activated);

const facts = computed(() => {
  const total = props.magazine?.total ?? slots.value.length;
  const occupied = slots.value.filter(slot => slot.disc != null).length;
  return { total, occupied, empty: Math.max(total - occupied, 0) };
});

watch(
  () => [props.visible, props.magazine?.id] as const,
  () => {
    selectedSlot.value = null;
    if (props.visible) {
      void loadSlots();
    }
  },
  { immediate: true }
);

async function loadSlots() {
  const magazineId = props.magazine?.id;
  if (!props.visible || !magazineId) {
    slots.value = [];
    error.value = "";
    return;
  }
  const seq = ++requestSeq;
  loading.value = true;
  error.value = "";
  try {
    const list = await queryMagazineSlotsApi(magazineId);
    if (seq !== requestSeq) return;
    slots.value = toSlots(list || []);
  } catch (err: any) {
    if (seq !== requestSeq) return;
    slots.value = [];
    error.value = err?.msg || err?.message || "槽位加载失败";
  } finally {
    if (seq === requestSeq) {
      loading.value = false;
    }
  }
}

function selectSlot(slot: SlotView) {
  selectedSlot.value = slot.disc ? slot : null;
}

async function run(action: () => Promise<unknown>, success: string) {
  busy.value = true;
  try {
    await action();
    ElMessage.success(success);
    emit("refresh");
  } catch (err: any) {
    ElMessage.error(err?.msg || err?.message || "操作失败");
  } finally {
    busy.value = false;
  }
}

function openMagazine() {
  if (!props.magazine) return;
  void run(() => createOpenMagazineTaskApi({ deviceId: props.deviceId, magazineId: props.magazine!.id }), "已创建拉开盘匣任务");
}

function closeMagazine() {
  if (!props.magazine) return;
  void run(() => createCloseMagazineTaskApi({ deviceId: props.deviceId, magazineId: props.magazine!.id }), "已创建关闭盘匣任务");
}

function createBurn() {
  const disc = selectedSlot.value?.disc;
  if (!disc) return;
  void run(() => createBurnTaskApi({ discId: disc.id }), "已创建刻录任务");
}

function createScan() {
  const disc = selectedSlot.value?.disc;
  if (!disc) return;
  void run(() => createScanTaskApi({ discId: disc.id }), "已创建扫描任务");
}

function createMigrate() {
  const disc = selectedSlot.value?.disc;
  if (!disc) return;
  void run(() => createMigrateTaskApi({ discId: disc.id }), "已创建回迁任务");
}

const SIDE_STATUS_LABEL: Record<string, string> = {
  UNUSED: "未使用",
  WRITING: "写入中",
  FULL: "已写满",
  CLOSED: "已关闭",
  ABNORMAL: "异常",
  BAD: "坏盘"
};

function sideStatusLabel(status: string) {
  return SIDE_STATUS_LABEL[status] || status || "-";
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

function pad(value?: number) {
  return value == null ? "--" : String(value).padStart(2, "0");
}
</script>

<style scoped>
.dialog-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px 20px;
  padding-right: 42px;
}
.dialog-identity {
  display: flex;
  flex-shrink: 0;
  align-items: flex-start;
  gap: 16px;
  min-width: 0;
}
.dialog-badge {
  display: inline-flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  width: 64px;
  height: 64px;
  color: var(--el-color-primary, #409eff);
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 0.04em;
  background: var(--el-color-primary-light-9, #ecf5ff);
  border: 1px solid var(--el-color-primary-light-7, #b3d8ff);
  border-radius: 10px;
}
.dialog-title {
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-width: 0;
}
.dialog-heading {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  color: var(--el-text-color-primary, #303133);
  font-size: 18px;
  font-weight: 600;
  line-height: 1.2;
}
.dialog-subtitle {
  color: var(--el-text-color-secondary, #909399);
  font-size: 12px;
}
.fact-state {
  padding: 2px 9px;
  color: var(--el-color-success, #67c23a);
  font-size: 12px;
  line-height: 16px;
  background: var(--el-color-success-light-9, #f0f9eb);
  border: 1px solid var(--el-color-success-light-5, #b3e19d);
  border-radius: 999px;
}
.fact-state.is-off {
  color: var(--el-color-info, #909399);
  background: var(--el-fill-color-light, #f5f7fa);
  border-color: var(--el-border-color-lighter, #ebeef5);
}
.magazine-facts {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 6px 32px;
  width: min(460px, 100%);
  margin: 6px 0 0;
}
.fact {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
  font-size: 12px;
  line-height: 20px;
}
.fact dt {
  color: var(--el-text-color-secondary, #909399);
  font-weight: 400;
  white-space: nowrap;
}
.fact dd {
  margin: 0;
  color: var(--el-text-color-primary, #303133);
  font-weight: 500;
  font-variant-numeric: tabular-nums;
  text-align: right;
}
.dialog-actions {
  display: flex;
  flex-wrap: wrap;
  flex-shrink: 0;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;
}
.dialog-selected {
  color: var(--el-text-color-secondary, #909399);
  font-size: 12px;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.action-divider {
  width: 1px;
  height: 18px;
  background: var(--el-border-color, #dcdfe6);
}
.dialog-body {
  min-height: 200px;
  overscroll-behavior: contain;
}
.dialog-body--loading {
  min-height: 320px;
}
.slot-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 12px;
}
.slot-card {
  display: flex;
  flex-direction: column;
  gap: 5px;
  min-width: 0;
  min-height: 150px;
  padding: 10px 12px;
  text-align: left;
  cursor: pointer;
  background: var(--next-bg-main-color, #fff);
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  border-left-width: 2px;
  border-radius: 9px;
  transition:
    border-color 0.15s ease,
    background-color 0.15s ease;
}
.slot-card:hover {
  background: var(--el-fill-color-lighter, #fafafa);
  border-color: var(--el-border-color, #dcdfe6);
}
.slot-card.is-occupied {
  border-left-color: var(--el-color-primary, #409eff);
}
.slot-card.is-selected {
  border-color: var(--el-color-primary, #409eff);
  box-shadow: 0 0 0 1px var(--el-color-primary, #409eff) inset;
  background: var(--el-color-primary-light-9, #ecf5ff);
}
.slot-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.slot-code {
  color: var(--el-text-color-primary, #303133);
  font-size: 13px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}
.slot-state {
  padding: 2px 7px;
  color: var(--el-text-color-secondary, #909399);
  font-size: 11px;
  line-height: 1.35;
  background: var(--el-fill-color-light, #f5f7fa);
  border-radius: 999px;
}
.slot-state.is-on {
  color: var(--el-color-primary, #409eff);
  background: var(--el-color-primary-light-9, #ecf5ff);
}
.disc-code {
  overflow: hidden;
  color: var(--el-text-color-regular, #606266);
  font-size: 12px;
  font-variant-numeric: tabular-nums;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.disc-model {
  color: var(--el-text-color-secondary, #909399);
  font-size: 11px;
}
.disc-sides {
  display: flex;
  gap: 8px;
  margin-top: 4px;
}
.disc-face {
  display: flex;
  flex: 1 1 0;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  min-width: 0;
  padding: 8px 6px;
  background: var(--el-fill-color-lighter, #fafafa);
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  border-radius: 8px;
}
.platter {
  width: 42px;
  height: 42px;
  object-fit: contain;
  border-radius: 50%;
}
.face-side {
  color: var(--el-text-color-primary, #303133);
  font-size: 12px;
  font-weight: 700;
}
.face-status {
  color: var(--el-text-color-secondary, #909399);
  font-size: 11px;
}
.face-capacity {
  overflow: hidden;
  max-width: 100%;
  color: var(--el-text-color-secondary, #909399);
  font-size: 10px;
  font-variant-numeric: tabular-nums;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.disc-pending {
  padding: 12px 0;
  color: var(--el-text-color-secondary, #909399);
  font-size: 12px;
  text-align: center;
}
.slot-empty {
  display: flex;
  flex: 1;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  padding: 10px 0;
  text-align: center;
}
.empty-platter {
  width: 42px;
  height: 42px;
  margin-bottom: 2px;
  background: var(--el-fill-color-lighter, #fafafa);
  border: 1px dashed var(--el-border-color, #dcdfe6);
  border-radius: 50%;
}
.empty-title {
  color: var(--el-text-color-regular, #606266);
  font-size: 12px;
}
.empty-hint {
  color: var(--el-text-color-placeholder, #c0c4cc);
  font-size: 11px;
}
</style>

<style>
.magazine-dialog {
  max-width: 1320px;
  border-radius: 12px;
}
.magazine-dialog .el-dialog__header {
  padding: 18px 22px;
  margin-right: 0;
  border-bottom: 1px solid var(--el-border-color-lighter, #ebeef5);
}
.magazine-dialog .el-dialog__headerbtn {
  top: 18px;
  right: 18px;
}
.magazine-dialog .el-dialog__body {
  max-height: 72vh;
  padding: 18px 22px;
  overflow: auto;
  overscroll-behavior: contain;
}
@media (max-width: 900px) {
  .magazine-dialog {
    width: 96vw !important;
  }
}
@media (max-width: 720px) {
  .magazine-dialog .magazine-facts {
    grid-template-columns: minmax(0, 1fr);
    width: 100%;
  }
}
</style>
