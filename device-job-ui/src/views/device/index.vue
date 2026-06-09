<template>
  <div class="device-dashboard" v-loading="loading">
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

    <div class="device-tabs" v-if="devices.length">
      <div
        v-for="dev in devices"
        :key="dev.id"
        class="device-tab"
        :class="{ active: activeId === dev.id }"
        @click="selectDevice(dev.id)"
      >
        <span class="tab-dot" :class="dev.status || 'idle'" />
        <span class="tab-label">{{ dev.deviceName || dev.deviceCode }}</span>
      </div>
    </div>
    <el-empty v-else :image-size="80" description="暂无设备，点击「添加设备」添加" />

    <template v-if="activeDev">
      <section class="section">
        <div class="section-hd">
          <h3 class="section-tt">设备信息</h3>
          <div class="section-actions">
            <el-button size="small" type="primary" @click="handleCreateTask('BURN')">刻录</el-button>
            <el-button size="small" type="success" @click="handleCreateTask('MIGRATE')">回迁</el-button>
            <el-button size="small" type="warning" @click="handleCreateTask('CLEANUP')">清理</el-button>
            <el-button size="small" text type="primary" @click="handleDeviceEdit(activeDev)">编辑</el-button>
          </div>
        </div>
        <div class="section-body">
          <el-descriptions :column="3" border size="small">
            <el-descriptions-item label="设备ID">{{ activeDev.id }}</el-descriptions-item>
            <el-descriptions-item label="设备编码">{{ activeDev.deviceCode }}</el-descriptions-item>
            <el-descriptions-item label="设备名称">{{ activeDev.deviceName }}</el-descriptions-item>
            <el-descriptions-item label="主机地址">{{ activeDev.host }}</el-descriptions-item>
            <el-descriptions-item label="端口号">{{ activeDev.port }}</el-descriptions-item>
            <el-descriptions-item label="状态">{{ activeDev.status }}</el-descriptions-item>
          </el-descriptions>
        </div>
      </section>

      <section class="section">
        <div class="section-hd" @click="expandedId = expandedId === 'magazines' ? null : 'magazines'">
          <span class="section-arr" :class="{ open: expandedId === 'magazines' }">&#9654;</span>
          <h3 class="section-tt">盘匣</h3>
          <span class="section-badge">{{ magazines.length }}</span>
        </div>
        <div v-show="expandedId === 'magazines'" class="section-body">
          <div v-if="!magazines.length" class="empty-hint">暂无盘匣</div>
          <div v-for="mag in magazines" :key="mag.id" class="mag-item">
            <div class="mag-hd" @click="toggleMagazine(mag.id)">
              <span class="mag-arr" :class="{ open: openMagKeys.has(mag.id) }">&#9654;</span>
              <span class="mag-name">{{ mag.magazineName || mag.magazineCode }}</span>
              <span class="mag-count">编码: {{ mag.magazineCode }} | {{ discsByMagazine(mag.id).length }} 张光盘</span>
            </div>
            <div v-show="openMagKeys.has(mag.id)" class="disc-grid">
              <div v-if="!discsByMagazine(mag.id).length" class="empty-hint">暂无光盘</div>
              <div v-for="d in discsByMagazine(mag.id)" :key="d.id" class="disc-card">
                <svg class="disc-svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <circle cx="12" cy="12" r="9" />
                  <circle cx="12" cy="12" r="2" />
                </svg>
                <span class="disc-no">#{{ d.discNo }}</span>
                <span class="disc-type">{{ d.discType || "-" }}</span>
                <span class="disc-cap">{{ d.capacity || "-" }}</span>
                <el-tag v-if="d.writable" type="success" size="small" effect="plain">可写</el-tag>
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
          <span class="section-badge">{{ drives.length }}</span>
        </div>
        <div v-show="expandedId === 'drives'" class="section-body">
          <div class="batch-bar">
            <el-checkbox v-model="driveAllChecked" :indeterminate="driveIndeterminate" @change="checkAllDrives" />
            <el-button size="small" :disabled="!driveSelected.length" @click="handleCreateTask('BURN')">刻录</el-button>
            <el-button size="small" type="primary" :disabled="!driveSelected.length" @click="handleCreateTask('MIGRATE')"
              >回迁</el-button
            >
            <el-button size="small" type="warning" :disabled="!driveSelected.length" @click="handleCreateTask('CLEANUP')"
              >清理</el-button
            >
            <span v-if="driveSelected.length" class="batch-count">已选 {{ driveSelected.length }} 台</span>
          </div>
          <div v-if="!drives.length" class="empty-hint">暂无光驱</div>
          <div class="drive-grid">
            <div
              v-for="d in drives"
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
              <span class="drive-status" :class="(d.status || 'idle').toLowerCase()" />
              <span class="drive-name">{{ d.driveName || d.driveCode }}</span>
              <span class="drive-sn">{{ d.driveCode }}</span>
              <el-tag :type="statusTag(d.status)" size="small" effect="dark">{{ d.status || "空闲" }}</el-tag>
            </div>
          </div>
        </div>
      </section>

      <section class="section">
        <div class="section-hd" @click="expandedId = expandedId === 'robots' ? null : 'robots'">
          <span class="section-arr" :class="{ open: expandedId === 'robots' }">&#9654;</span>
          <h3 class="section-tt">机械手</h3>
          <span class="section-badge">{{ robots.length }}</span>
        </div>
        <div v-show="expandedId === 'robots'" class="section-body">
          <div v-if="!robots.length" class="empty-hint">暂无机械手</div>
          <div class="robot-grid">
            <div v-for="r in robots" :key="r.id" class="robot-card">
              <svg class="robot-svg" viewBox="0 0 80 100" fill="none" stroke="currentColor" stroke-width="1.8">
                <rect x="25" y="70" width="30" height="20" rx="4" />
                <rect x="20" y="62" width="40" height="10" rx="3" />
                <line x1="40" y1="62" x2="40" y2="30" />
                <line x1="40" y1="30" x2="55" y2="20" />
                <line x1="40" y1="30" x2="55" y2="40" />
                <line x1="24" y1="82" x2="18" y2="86" />
                <line x1="24" y1="86" x2="18" y2="90" />
                <line x1="56" y1="82" x2="62" y2="86" />
                <line x1="56" y1="86" x2="62" y2="90" />
                <g transform="translate(52, 0)">
                  <path d="M3,20 L0,12 L3,4 L6,12 Z" fill="currentColor" stroke="none" opacity="0.6" />
                  <circle cx="3" cy="4" r="1.5" fill="currentColor" stroke="none" />
                  <circle cx="3" cy="14" r="1.5" fill="currentColor" stroke="none" />
                  <line x1="3" y1="20" x2="3" y2="28" stroke-width="1.2" />
                  <path d="M-2,28 L8,28 L6,34 L0,34 Z" fill="currentColor" stroke="none" opacity="0.5" />
                </g>
              </svg>
              <span class="robot-status" :class="(r.status || 'idle').toLowerCase()" />
              <span class="robot-name">{{ r.robotName || r.robotCode }}</span>
              <span class="robot-sn">{{ r.robotCode }}</span>
              <el-tag :type="statusTag(r.status)" size="small" effect="dark">{{ r.status || "空闲" }}</el-tag>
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
        <el-descriptions-item label="设备名称">{{ addResult.deviceName }}</el-descriptions-item>
        <el-descriptions-item label="任务ID">{{ addResult.taskId }}</el-descriptions-item>
      </el-descriptions>
    </el-card>
  </div>
</template>

<script setup lang="ts" name="deviceManage">
import { ref, reactive, computed, onMounted } from "vue";
import { Plus, Refresh, CircleCheckFilled } from "@element-plus/icons-vue";
import { ElMessage } from "element-plus";
import {
  addDeviceApi,
  syncDeviceConfigApi,
  createTaskApi,
  getDeviceListApi,
  getDriveListApi,
  getMagazineListApi,
  getDiscListApi,
  getRobotListApi
} from "@/api/modules/system";
import type { System } from "@/api/interface";
import type { FormRules } from "element-plus";

const loading = ref(false);
const dialogVisible = ref(false);
const syncVisible = ref(false);
const saving = ref(false);
const syncSaving = ref(false);
const addResult = ref<System.Device.AddResult | null>(null);
const formRef = ref();
const syncFormRef = ref();
const activeId = ref<string | null>(null);
const expandedId = ref<string | null>("magazines");
const driveSelected = ref<string[]>([]);
const openMagKeys = ref(new Set<string>());

const devices = ref<any[]>([]);
const drives = ref<any[]>([]);
const magazines = ref<any[]>([]);
const discs = ref<any[]>([]);
const robots = ref<any[]>([]);

const driveAllChecked = computed(() => drives.value.length > 0 && driveSelected.value.length === drives.value.length);
const driveIndeterminate = computed(() => driveSelected.value.length > 0 && !driveAllChecked.value);

const activeDev = computed(() => devices.value.find((d: any) => d.id === activeId.value));
const stats = computed(() => [
  { val: devices.value.length, label: "设备" },
  { val: drives.value.length, label: "光驱" },
  { val: magazines.value.length, label: "盘匣" },
  { val: discs.value.length, label: "光盘" },
  { val: robots.value.length, label: "机械手" }
]);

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

function statusTag(s: string) {
  if (!s) return "info";
  const m: Record<string, string> = { IDLE: "warning", BUSY: "success", ONLINE: "success", FAULT: "danger", FAILED: "danger" };
  return m[s.toUpperCase()] || "info";
}

async function fetchDevices() {
  loading.value = true;
  try {
    const res: any = await getDeviceListApi();
    devices.value = Array.isArray(res) ? res : res.data || [];
    if (devices.value.length && !activeId.value) {
      selectDevice(devices.value[0].id);
    }
  } finally {
    loading.value = false;
  }
}

async function selectDevice(id: string) {
  activeId.value = id;
  driveSelected.value = [];
  loading.value = true;
  try {
    const [dr, mr, di, ro] = await Promise.all([
      getDriveListApi(id),
      getMagazineListApi(id),
      getDiscListApi(id),
      getRobotListApi(id)
    ]);
    drives.value = Array.isArray(dr) ? dr : dr.data || [];
    magazines.value = Array.isArray(mr) ? mr : mr.data || [];
    discs.value = Array.isArray(di) ? di : di.data || [];
    robots.value = Array.isArray(ro) ? ro : ro.data || [];
  } finally {
    loading.value = false;
  }
}

function toggleDriveSelect(id: string) {
  const idx = driveSelected.value.indexOf(id);
  if (idx >= 0) driveSelected.value.splice(idx, 1);
  else driveSelected.value.push(id);
}
function checkAllDrives(v: boolean) {
  driveSelected.value = v ? drives.value.map((d: any) => d.id) : [];
}

function toggleMagazine(id: string) {
  const s = new Set(openMagKeys.value);
  s.has(id) ? s.delete(id) : s.add(id);
  openMagKeys.value = s;
}
function discsByMagazine(magId: string) {
  return discs.value.filter((d: any) => d.magazineId === magId);
}

async function handleCreateTask(taskType: string) {
  if (!activeId.value) return;
  try {
    await createTaskApi({ deviceId: activeId.value, taskType });
    ElMessage.success(`${taskType} 任务已创建`);
  } catch {
    /* handled */
  }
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
    fetchDevices();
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
    fetchDevices();
  } catch {
    /* handled */
  } finally {
    syncSaving.value = false;
  }
}

function handleDeviceEdit(d: any) {
  ElMessage.info(`编辑: ${d.deviceName}`);
}

onMounted(() => {
  fetchDevices();
});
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
  grid-template-columns: repeat(5, 1fr);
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
.drive-card .drive-status.idle {
  background: var(--el-color-warning, #e6a23c);
  color: var(--el-color-warning, #e6a23c);
}
.drive-card .drive-status.busy,
.drive-card .drive-status.online {
  background: var(--el-color-success, #67c23a);
  color: var(--el-color-success, #67c23a);
}
.drive-card .drive-status.fault,
.drive-card .drive-status.failed {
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
  border-radius: 6px;
  cursor: pointer;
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
.robot-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
  gap: 12px;
}
.robot-card {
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
.robot-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.06);
}
.robot-svg {
  width: 60px;
  height: 75px;
  color: var(--el-color-primary, #409eff);
  opacity: 0.75;
}
.robot-card .robot-status {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  box-shadow: 0 0 6px currentColor;
}
.robot-card .robot-status.idle {
  background: var(--el-color-warning, #e6a23c);
  color: var(--el-color-warning, #e6a23c);
}
.robot-card .robot-status.busy,
.robot-card .robot-status.online {
  background: var(--el-color-success, #67c23a);
  color: var(--el-color-success, #67c23a);
}
.robot-card .robot-status.fault,
.robot-card .robot-status.failed {
  background: var(--el-color-danger, #f56c6c);
  color: var(--el-color-danger, #f56c6c);
}
.robot-card .robot-name {
  font-size: 13px;
  font-weight: 600;
  text-align: center;
}
.robot-card .robot-sn {
  font-size: 11px;
  color: var(--el-text-color-placeholder, #c0c4cc);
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
