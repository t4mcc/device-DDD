<template>
  <div class="device-dashboard">
    <div class="top-bar">
      <el-button type="primary" :icon="Plus" @click="handleAdd">添加设备</el-button>
      <el-button :icon="Refresh" @click="handleSync">同步配置</el-button>
    </div>

    <div class="stats-row">
      <div class="stat-card" v-for="s in stats" :key="s.label">
        <span class="stat-val">{{ s.val }}</span>
        <span class="stat-lbl">{{ s.label }}</span>
      </div>
    </div>

    <div class="device-tabs">
      <div
        v-for="dev in devices"
        :key="dev.id"
        class="device-tab"
        :class="{ active: activeId === dev.id }"
        @click="activeId = dev.id"
      >
        <span class="tab-dot" :class="dev.status" />
        <span class="tab-label">{{ dev.name }}</span>
      </div>
    </div>

    <template v-if="activeDev">
      <section class="section">
        <div class="section-hd">
          <h3 class="section-tt">设备信息</h3>
          <div class="section-actions">
            <el-button size="small" text type="primary" @click="handleDeviceEdit(activeDev)">编辑</el-button>
            <el-button size="small" text type="danger" @click="handleDeviceDelete(activeDev)">删除</el-button>
          </div>
        </div>
        <div class="section-body">
          <el-descriptions :column="3" border size="small">
            <el-descriptions-item label="设备名称">{{ activeDev.name }}</el-descriptions-item>
            <el-descriptions-item label="设备SN">{{ activeDev.deviceId }}</el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag :type="statusTag(activeDev.status)" size="small" effect="dark">{{ statusLabel(activeDev.status) }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="主机地址">{{ activeDev.host }}</el-descriptions-item>
            <el-descriptions-item label="端口号">{{ activeDev.port }}</el-descriptions-item>
            <el-descriptions-item label="光驱数量">{{ activeDev.drives.length }}</el-descriptions-item>
          </el-descriptions>
        </div>
      </section>

      <section class="section">
        <div class="section-hd" @click="expandedId = expandedId === 'magazines' ? null : 'magazines'">
          <span class="section-arr" :class="{ open: expandedId === 'magazines' }">&#9654;</span>
          <h3 class="section-tt">盘匣</h3>
          <span class="section-badge">{{ activeDev.magazines.length }}</span>
          <div class="section-actions" @click.stop>
            <el-button size="small" :icon="Plus" @click="handleMagazineAdd(activeDev)">添加盘匣</el-button>
          </div>
        </div>
        <div v-show="expandedId === 'magazines'" class="section-body">
          <div v-if="!activeDev.magazines.length" class="empty-hint">暂无盘匣</div>
          <div v-for="mag in activeDev.magazines" :key="mag.id" class="mag-item">
            <div class="mag-hd" @click="toggleMagazine(mag.id)">
              <span class="mag-arr" :class="{ open: openKeys.has(mag.id) }">&#9654;</span>
              <span class="mag-name">{{ mag.name }}</span>
              <span class="mag-count">{{ mag.discs.length }} 张光盘</span>
              <div class="row-ops" @click.stop>
                <el-button size="small" text @click="handleMagazineLoad(activeDev, mag)">加载</el-button>
                <el-button size="small" text type="danger" @click="handleMagazineEject(activeDev, mag)">弹出</el-button>
              </div>
            </div>
            <div v-show="openKeys.has(mag.id)" class="disc-grid">
              <div v-for="disc in mag.discs" :key="disc.id" class="disc-card">
                <svg class="disc-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <circle cx="12" cy="12" r="9" />
                  <circle cx="12" cy="12" r="2" />
                </svg>
                <span class="disc-no">#{{ disc.no }}</span>
                <span class="disc-type">{{ disc.type }}</span>
                <span class="disc-cap">{{ disc.capacity }}</span>
                <el-tag v-if="disc.writable" type="success" size="small" effect="plain">可写</el-tag>
                <el-tag v-else type="info" size="small" effect="plain">只读</el-tag>
              </div>
            </div>
          </div>
        </div>
      </section>

      <section class="section">
        <div class="section-hd" @click="expandedId = expandedId === 'drives' ? null : 'drives'">
          <span class="section-arr" :class="{ open: expandedId === 'drives' }">&#9654;</span>
          <h3 class="section-tt">光驱</h3>
          <span class="section-badge">{{ activeDev.drives.length }}</span>
          <div class="section-actions" @click.stop>
            <el-button size="small" :icon="Plus" @click="handleDriveAdd(activeDev)">添加光驱</el-button>
          </div>
        </div>
        <div v-show="expandedId === 'drives'" class="section-body">
          <div class="batch-bar">
            <el-checkbox v-model="driveAllChecked" :indeterminate="driveIndeterminate" @change="checkAllDrives" />
            <el-button size="small" :disabled="!driveSelected.length" @click="handleDriveReadBatch">读取</el-button>
            <el-button size="small" type="primary" :disabled="!driveSelected.length" @click="handleDriveBurnBatch"
              >刻录</el-button
            >
            <el-button size="small" type="danger" :disabled="!driveSelected.length" @click="handleDriveEjectBatch"
              >弹出</el-button
            >
            <span v-if="driveSelected.length" class="batch-count">已选 {{ driveSelected.length }} 台</span>
          </div>
          <div v-if="!activeDev.drives.length" class="empty-hint">暂无光驱</div>
          <div class="drive-grid">
            <div
              v-for="d in activeDev.drives"
              :key="d.id"
              class="drive-card"
              :class="{ checked: driveSelected.includes(d.id) }"
              @click="toggleDriveSelect(d.id)"
            >
              <el-checkbox :model-value="driveSelected.includes(d.id)" @click.stop />
              <svg class="drive-svg" viewBox="0 0 48 48" fill="none" stroke="currentColor" stroke-width="1.5">
                <rect x="6" y="8" width="36" height="32" rx="4" />
                <rect x="10" y="14" width="28" height="4" rx="2" />
                <circle cx="24" cy="30" r="7" />
                <circle cx="24" cy="30" r="2" fill="currentColor" />
              </svg>
              <span class="drive-status" :class="d.status" />
              <span class="drive-name">{{ d.name }}</span>
              <span class="drive-sn">SN: {{ d.deviceId }}</span>
              <el-tag :type="statusTag(d.status)" size="small" effect="dark">{{ statusLabel(d.status) }}</el-tag>
            </div>
          </div>
        </div>
      </section>
    </template>

    <el-dialog v-model="dialogVisible" title="添加设备" width="500px" :close-on-click-modal="false" @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="设备名称" prop="deviceName"
          ><el-input v-model="form.deviceName" placeholder="请输入设备名称"
        /></el-form-item>
        <el-form-item label="主机地址" prop="host"><el-input v-model="form.host" placeholder="请输入主机地址" /></el-form-item>
        <el-form-item label="端口号" prop="port"><el-input-number v-model="form.port" :min="1" :max="65535" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSubmit">提交</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="syncVisible" title="同步配置" width="500px" :close-on-click-modal="false" @closed="resetSyncForm">
      <el-form ref="syncFormRef" :model="syncForm" :rules="syncRules" label-width="100px">
        <el-form-item label="设备编码" prop="deviceCode"
          ><el-input v-model="syncForm.deviceCode" placeholder="请输入设备编码"
        /></el-form-item>
        <el-form-item label="设备名称" prop="deviceName"
          ><el-input v-model="syncForm.deviceName" placeholder="请输入设备名称"
        /></el-form-item>
        <el-form-item label="主机地址" prop="host"
          ><el-input v-model="syncForm.host" placeholder="请输入主机地址"
        /></el-form-item>
        <el-form-item label="端口号" prop="port"><el-input-number v-model="syncForm.port" :min="1" :max="65535" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="syncVisible = false">取消</el-button>
        <el-button type="primary" :loading="syncSaving" @click="handleSyncSubmit">提交</el-button>
      </template>
    </el-dialog>

    <el-card v-if="addResult" shadow="never" class="result-card">
      <template #header><el-tag type="success" effect="dark" :icon="CircleCheckFilled">添加成功</el-tag></template>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="设备ID">{{ addResult.deviceId }}</el-descriptions-item>
        <el-descriptions-item label="设备编码">{{ addResult.deviceCode }}</el-descriptions-item>
        <el-descriptions-item label="设备名称">{{ addResult.deviceName }}</el-descriptions-item>
        <el-descriptions-item label="任务ID">{{ addResult.taskId }}</el-descriptions-item>
      </el-descriptions>
      <el-alert v-if="!addResult.syncResult" type="info" :closable="false" show-icon title="设备注册成功，正在后台同步设备资源..." />
      <template v-if="addResult.syncResult">
        <el-divider content-position="left">同步结果</el-divider>
        <el-descriptions :column="3" border size="small">
          <el-descriptions-item label="驱动器">{{ addResult.syncResult.driveCount }}</el-descriptions-item>
          <el-descriptions-item label="仓位">{{ addResult.syncResult.magazineCount }}</el-descriptions-item>
          <el-descriptions-item label="机器人">{{ addResult.syncResult.robotCount }}</el-descriptions-item>
          <el-descriptions-item label="新增">{{ addResult.syncResult.createdCount }}</el-descriptions-item>
          <el-descriptions-item label="更新">{{ addResult.syncResult.updatedCount }}</el-descriptions-item>
        </el-descriptions>
      </template>
    </el-card>
  </div>
</template>

<script setup lang="ts" name="deviceManage">
import { ref, reactive, computed, watch } from "vue";
import { Plus, Refresh, CircleCheckFilled } from "@element-plus/icons-vue";
import { ElMessage } from "element-plus";
import { addDeviceApi, syncDeviceConfigApi } from "@/api/modules/system";
import type { System } from "@/api/interface";
import type { FormRules } from "element-plus";

type DriveStatus = "running" | "idle" | "fault";
type DiscType = "DVD" | "Blu-ray" | "CD";
interface Disc {
  id: number;
  no: string;
  type: DiscType;
  capacity: string;
  writable: boolean;
}
interface Magazine {
  id: number;
  name: string;
  discs: Disc[];
}
interface Drive {
  id: number;
  deviceId: string;
  name: string;
  status: DriveStatus;
}
interface Device {
  id: number;
  deviceId: string;
  name: string;
  host: string;
  port: number;
  status: DriveStatus;
  drives: Drive[];
  magazines: Magazine[];
}

const dialogVisible = ref(false);
const syncVisible = ref(false);
const saving = ref(false);
const syncSaving = ref(false);
const addResult = ref<System.Device.AddResult | null>(null);
const formRef = ref();
const syncFormRef = ref();
const activeId = ref<number | null>(null);
const expandedId = ref<string | null>("magazines");
const openKeys = ref(new Set<number>());
const driveSelected = ref<number[]>([]);

const driveAllChecked = computed(() => {
  if (!activeDev.value) return false;
  return activeDev.value.drives.length > 0 && driveSelected.value.length === activeDev.value.drives.length;
});
const driveIndeterminate = computed(() => driveSelected.value.length > 0 && !driveAllChecked.value);

const form = reactive<System.Device.AddRequest>({ deviceName: "", host: "", port: 8080 });
const syncForm = reactive<System.Device.SyncRequest>({ deviceCode: "", deviceName: "", host: "", port: 8080 });
const rules: FormRules = {
  deviceName: [{ required: true, message: "请输入设备名称" }],
  host: [{ required: true, message: "请输入主机地址" }],
  port: [{ required: true, message: "请输入端口号" }]
};
const syncRules: FormRules = {
  deviceCode: [{ required: true, message: "请输入设备编码" }],
  deviceName: [{ required: true, message: "请输入设备名称" }],
  host: [{ required: true, message: "请输入主机地址" }],
  port: [{ required: true, message: "请输入端口号" }]
};

const devices = ref<Device[]>([
  {
    id: 1,
    deviceId: "DEV-001",
    name: "刻录工作站 Alpha",
    host: "192.168.1.10",
    port: 5900,
    status: "running",
    drives: [
      { id: 1, deviceId: "DRV-A001", name: "Sony Optiarc AD-7280S", status: "running" },
      { id: 2, deviceId: "DRV-A002", name: "Pioneer BDR-212DBK", status: "idle" }
    ],
    magazines: [
      {
        id: 1,
        name: "盘匣 A1",
        discs: [
          { id: 1, no: "D-001", type: "Blu-ray", capacity: "25 GB", writable: false },
          { id: 2, no: "D-002", type: "Blu-ray", capacity: "50 GB", writable: true },
          { id: 3, no: "D-003", type: "DVD", capacity: "4.7 GB", writable: true }
        ]
      }
    ]
  },
  {
    id: 2,
    deviceId: "DEV-002",
    name: "数据归档节点 Beta",
    host: "192.168.1.11",
    port: 5900,
    status: "idle",
    drives: [{ id: 3, deviceId: "DRV-B001", name: "LG WH16NS60", status: "idle" }],
    magazines: [
      {
        id: 2,
        name: "盘匣 B1",
        discs: [
          { id: 4, no: "D-004", type: "Blu-ray", capacity: "100 GB", writable: false },
          { id: 5, no: "D-005", type: "DVD", capacity: "8.5 GB", writable: true }
        ]
      },
      {
        id: 3,
        name: "盘匣 B2",
        discs: [
          { id: 6, no: "D-006", type: "CD", capacity: "700 MB", writable: true },
          { id: 7, no: "D-007", type: "Blu-ray", capacity: "25 GB", writable: true },
          { id: 8, no: "D-008", type: "DVD", capacity: "4.7 GB", writable: false },
          { id: 9, no: "D-009", type: "Blu-ray", capacity: "50 GB", writable: true }
        ]
      }
    ]
  }
]);

activeId.value = devices.value[0]?.id ?? null;

watch(activeId, () => {
  driveSelected.value = [];
});

const activeDev = computed(() => devices.value.find(d => d.id === activeId.value));
const totalDiscs = computed(() => devices.value.reduce((s, d) => s + d.magazines.reduce((ss, m) => ss + m.discs.length, 0), 0));
const totalDrives = computed(() => devices.value.reduce((s, d) => s + d.drives.length, 0));
const totalMagazines = computed(() => devices.value.reduce((s, d) => s + d.magazines.length, 0));
const stats = computed(() => [
  { val: devices.value.length, label: "设备" },
  { val: totalDrives.value, label: "光驱" },
  { val: totalMagazines.value, label: "盘匣" },
  { val: totalDiscs.value, label: "光盘" }
]);

const statusMap: Record<DriveStatus, string> = { running: "运行中", idle: "空闲", fault: "故障" };
const statusTagMap: Record<DriveStatus, string> = { running: "success", idle: "warning", fault: "danger" };
function statusLabel(s: DriveStatus) {
  return statusMap[s];
}
function statusTag(s: DriveStatus) {
  return statusTagMap[s];
}

function toggleMagazine(id: number) {
  const s = new Set(openKeys.value);
  s.has(id) ? s.delete(id) : s.add(id);
  openKeys.value = s;
}

function handleAdd() {
  form.deviceName = "";
  form.host = "";
  form.port = 8080;
  dialogVisible.value = true;
}
function handleSync() {
  syncForm.deviceCode = "";
  syncForm.deviceName = "";
  syncForm.host = "";
  syncForm.port = 8080;
  syncVisible.value = true;
}
function resetForm() {
  formRef.value?.clearValidate();
}
function resetSyncForm() {
  syncFormRef.value?.clearValidate();
}

async function handleSubmit() {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;
  saving.value = true;
  try {
    const res: any = await addDeviceApi(form);
    addResult.value = res.data as System.Device.AddResult;
    dialogVisible.value = false;
    ElMessage.success("设备添加成功");
  } catch {
    /* handled */
  } finally {
    saving.value = false;
  }
}
async function handleSyncSubmit() {
  const valid = await syncFormRef.value?.validate().catch(() => false);
  if (!valid) return;
  syncSaving.value = true;
  try {
    await syncDeviceConfigApi(syncForm);
    ElMessage.success("配置同步成功");
    syncVisible.value = false;
  } catch {
    /* handled */
  } finally {
    syncSaving.value = false;
  }
}

function handleDeviceEdit(d: Device) {
  ElMessage.info(`编辑: ${d.name}`);
}
function handleDeviceDelete(d: Device) {
  ElMessage.info(`删除: ${d.name}`);
}
function handleDriveAdd(d: Device) {
  ElMessage.info(`为 ${d.name} 添加光驱`);
}
function handleMagazineAdd(d: Device) {
  ElMessage.info(`为 ${d.name} 添加盘匣`);
}
function handleMagazineLoad(d: Device, m: Magazine) {
  ElMessage.info(`加载 ${d.name}/${m.name}`);
}
function handleMagazineEject(d: Device, m: Magazine) {
  ElMessage.info(`弹出 ${d.name}/${m.name}`);
}

function toggleDriveSelect(id: number) {
  const idx = driveSelected.value.indexOf(id);
  if (idx >= 0) driveSelected.value.splice(idx, 1);
  else driveSelected.value.push(id);
}
function checkAllDrives(v: boolean) {
  if (!activeDev.value) return;
  driveSelected.value = v ? activeDev.value.drives.map(d => d.id) : [];
}

function handleDriveReadBatch() {
  const count = driveSelected.value.length;
  ElMessage.success(`读取 ${count} 台光驱`);
  driveSelected.value = [];
}
function handleDriveBurnBatch() {
  const count = driveSelected.value.length;
  ElMessage.success(`刻录 ${count} 台光驱`);
  driveSelected.value = [];
}
function handleDriveEjectBatch() {
  const count = driveSelected.value.length;
  ElMessage.success(`弹出 ${count} 台光驱`);
  driveSelected.value = [];
}
</script>

<style scoped>
.device-dashboard {
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.top-bar {
  display: flex;
  gap: 8px;
}

.stats-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
}
.stat-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 16px;
  border-radius: 10px;
  background: var(--el-fill-color-light, #f5f7fa);
}
.stat-val {
  font-size: 26px;
  font-weight: 700;
  color: var(--el-color-primary, #409eff);
}
.stat-lbl {
  font-size: 13px;
  color: var(--el-text-color-secondary, #909399);
}

.device-tabs {
  display: flex;
  gap: 4px;
  border-bottom: 2px solid var(--el-border-color-light, #e4e7ed);
}
.device-tab {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 20px;
  cursor: pointer;
  border-radius: 8px 8px 0 0;
  font-size: 14px;
  font-weight: 500;
  color: var(--el-text-color-secondary, #909399);
  transition: all 0.15s;
  border: 1px solid transparent;
  border-bottom: none;
}
.device-tab:hover {
  color: var(--el-color-primary, #409eff);
  background: var(--el-fill-color-light, #f5f7fa);
}
.device-tab.active {
  color: var(--el-color-primary, #409eff);
  background: var(--el-color-primary-light-9, #ecf5ff);
  border-color: var(--el-border-color-light, #e4e7ed);
}
.tab-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}
.tab-dot.running {
  background: var(--el-color-success, #67c23a);
}
.tab-dot.idle {
  background: var(--el-color-warning, #e6a23c);
}
.tab-dot.fault {
  background: var(--el-color-danger, #f56c6c);
}

.section {
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  border-radius: 10px;
  overflow: hidden;
}
.section-hd {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 18px;
  cursor: pointer;
  user-select: none;
  background: var(--el-fill-color-lighter, #fafafa);
  border-bottom: 1px solid var(--el-border-color-extra-light, #f2f6fc);
}
.section-hd:hover {
  background: var(--el-fill-color-light, #f5f7fa);
}
.section-arr {
  font-size: 12px;
  color: var(--el-text-color-placeholder, #c0c4cc);
  transition: transform 0.2s;
}
.section-arr.open {
  transform: rotate(90deg);
}
.section-tt {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
}
.section-badge {
  font-size: 12px;
  background: var(--el-color-primary-light-9, #ecf5ff);
  color: var(--el-color-primary, #409eff);
  padding: 1px 8px;
  border-radius: 10px;
}
.section-actions {
  margin-left: auto;
  display: flex;
  gap: 6px;
}
.section-body {
  padding: 14px;
}
.empty-hint {
  padding: 16px;
  text-align: center;
  color: var(--el-text-color-placeholder, #c0c4cc);
  font-size: 13px;
}

.drive-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(170px, 1fr));
  gap: 12px;
}
.drive-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 16px 12px;
  border-radius: 10px;
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  background: var(--el-fill-color-lighter, #fafafa);
  transition:
    transform 0.15s,
    box-shadow 0.15s;
}
.drive-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.06);
}
.drive-card.checked {
  border-color: var(--el-color-primary, #409eff);
  background: var(--el-color-primary-light-9, #ecf5ff);
}
.drive-svg {
  width: 48px;
  height: 48px;
  color: var(--el-color-primary, #409eff);
  opacity: 0.7;
}
.drive-card .drive-status {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  box-shadow: 0 0 6px currentColor;
}
.drive-card .drive-status.running {
  background: var(--el-color-success, #67c23a);
  color: var(--el-color-success, #67c23a);
}
.drive-card .drive-status.idle {
  background: var(--el-color-warning, #e6a23c);
  color: var(--el-color-warning, #e6a23c);
}
.drive-card .drive-status.fault {
  background: var(--el-color-danger, #f56c6c);
  color: var(--el-color-danger, #f56c6c);
}
.drive-card .drive-name {
  font-size: 13px;
  font-weight: 600;
  text-align: center;
}
.drive-card .drive-sn {
  font-size: 11px;
  color: var(--el-text-color-placeholder, #c0c4cc);
}

.batch-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
  padding: 8px 0;
}
.batch-count {
  font-size: 12px;
  color: var(--el-color-primary, #409eff);
  margin-left: 4px;
}

.mag-item {
  border-radius: 6px;
  overflow: hidden;
}
.mag-item + .mag-item {
  margin-top: 2px;
}
.mag-hd {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 4px;
  cursor: pointer;
  border-radius: 6px;
  transition: background 0.15s;
  user-select: none;
}
.mag-hd:hover {
  background: var(--el-fill-color-light, #f5f7fa);
}
.mag-arr {
  font-size: 11px;
  color: var(--el-text-color-placeholder, #c0c4cc);
  transition: transform 0.2s;
}
.mag-arr.open {
  transform: rotate(90deg);
}
.mag-name {
  font-size: 13px;
  font-weight: 600;
}
.mag-count {
  font-size: 12px;
  color: var(--el-text-color-secondary, #909399);
}

.disc-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(100px, 1fr));
  gap: 6px;
  padding: 0 4px 8px;
}
.disc-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  padding: 8px 4px;
  border-radius: 6px;
  background: var(--el-fill-color-light, #f5f7fa);
  border: 1px solid var(--el-border-color-extra-light, #f2f6fc);
  transition: transform 0.15s;
}
.disc-card:hover {
  transform: translateY(-1px);
}
.disc-svg {
  width: 22px;
  height: 22px;
  color: var(--el-color-primary-light-3, #79bbff);
}
.disc-no {
  font-size: 11px;
  font-weight: 600;
}
.disc-type {
  font-size: 10px;
  color: var(--el-color-primary, #409eff);
}
.disc-cap {
  font-size: 10px;
  color: var(--el-text-color-secondary, #909399);
}

.result-card {
  margin-top: 8px;
}

@media (max-width: 768px) {
  .stats-row {
    grid-template-columns: repeat(2, 1fr);
  }
  .device-tabs {
    overflow-x: auto;
  }
}
</style>
