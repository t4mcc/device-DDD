<template>
  <div class="card table-box">
    <div class="stats-row">
      <div class="stat-card" v-for="s in stats" :key="s.label" :class="s.cls">
        <div class="stat-val">{{ s.val }}</div>
        <div class="stat-label">{{ s.label }}</div>
      </div>
    </div>

    <div class="table-header">
      <div class="header-button-lf">
        <el-button type="primary" :icon="CirclePlus" @click="handleAdd">创建任务</el-button>
        <el-button :icon="RefreshRight" circle @click="fetchGroupList" />
      </div>
      <div class="header-button-ri">
        <el-select v-model="filterStatus" placeholder="状态筛选" clearable style="width: 140px" @change="onFilterChange">
          <el-option v-for="s in statusOptions" :key="s" :label="s" :value="s" />
        </el-select>
        <el-select v-model="filterType" placeholder="类型筛选" clearable style="width: 140px" @change="onFilterChange">
          <el-option v-for="t in typeOptions" :key="t" :label="t" :value="t" />
        </el-select>
      </div>
    </div>

    <el-table v-loading="loading" :data="tableData" border stripe row-key="id" @expand-change="onExpandChange">
      <el-table-column type="expand" width="50">
        <template #default="{ row }">
          <el-table :data="row._children || []" border stripe size="small" class="sub-table">
            <el-table-column label="子任务" min-width="160">
              <template #default="{ row: sub }">
                <span class="sub-task-name">{{ sub.taskName }}</span>
                <el-tag type="info" size="small" effect="plain" class="step-tag">{{ sub.stepCode }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="120" align="center">
              <template #default="{ row: sub }">
                <el-tag :type="subStatusTag(sub.status)" size="small">
                  {{ sub.status || "PENDING" }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="光盘ID" width="110" align="center">
              <template #default="{ row: sub }">
                {{ sub.discId ?? "-" }}
              </template>
            </el-table-column>
            <el-table-column label="光驱ID" width="110" align="center">
              <template #default="{ row: sub }">
                {{ sub.driveId ?? "-" }}
              </template>
            </el-table-column>
            <el-table-column label="错误信息" min-width="200">
              <template #default="{ row: sub }">
                <span v-if="sub.errorMessage" class="err-text">{{ sub.errorMessage }}</span>
                <span v-else>-</span>
              </template>
            </el-table-column>
          </el-table>
        </template>
      </el-table-column>
      <el-table-column prop="taskName" label="任务组" min-width="200" show-overflow-tooltip />
      <el-table-column prop="taskType" label="类型" width="110" align="center">
        <template #default="{ row }">
          <el-tag :type="typeTag(row.taskType)" size="small">{{ row.taskType }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="statusTag(row.status)" size="small">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="deviceId" label="设备ID" width="120" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.deviceId ?? "-" }}
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="170" align="center" />
      <el-table-column label="操作" width="100" fixed="right" align="center">
        <template #default="{ row }">
          <el-button link type="primary" :icon="View" @click="handleView(row)">详情</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="createVisible" title="创建任务" width="450px" :close-on-click-modal="false" @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="90px">
        <el-form-item label="设备ID" prop="deviceId">
          <el-input-number v-model="form.deviceId" :min="1" placeholder="请输入设备ID" style="width: 100%" />
        </el-form-item>
        <el-form-item label="任务类型" prop="taskType">
          <el-select v-model="form.taskType" placeholder="请选择任务类型" style="width: 100%">
            <el-option label="BURN - 刻录" value="BURN" />
            <el-option label="MIGRATE - 迁移" value="MIGRATE" />
            <el-option label="CLEANUP - 清理" value="CLEANUP" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取 消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">创 建</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailVisible" title="任务详情" width="800px" :close-on-click-modal="false">
      <template v-if="currentGroup">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="任务ID" :span="2">{{ currentGroup.id }}</el-descriptions-item>
          <el-descriptions-item label="任务名称">{{ currentGroup.taskName }}</el-descriptions-item>
          <el-descriptions-item label="类型">
            <el-tag :type="typeTag(currentGroup.taskType)" size="small">{{ currentGroup.taskType }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="statusTag(currentGroup.status)" size="small">{{ currentGroup.status }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="设备ID">{{ currentGroup.deviceId || "-" }}</el-descriptions-item>
          <el-descriptions-item label="光盘ID">{{ currentGroup.discId ?? "-" }}</el-descriptions-item>
          <el-descriptions-item label="光驱ID">{{ currentGroup.driveId ?? "-" }}</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ currentGroup.createTime || "-" }}</el-descriptions-item>
          <el-descriptions-item label="更新时间">{{ currentGroup.updateTime || "-" }}</el-descriptions-item>
        </el-descriptions>
        <div class="detail-sub-section">
          <div class="detail-sub-title">子任务</div>
          <el-table :data="detailChildren" border stripe size="small">
            <el-table-column label="子任务" min-width="160">
              <template #default="{ row: sub }">
                <span class="sub-task-name">{{ sub.taskName }}</span>
                <el-tag type="info" size="small" effect="plain" class="step-tag">{{ sub.stepCode }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="120" align="center">
              <template #default="{ row: sub }">
                <el-tag :type="subStatusTag(sub.status)" size="small">
                  {{ sub.status || "PENDING" }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="光盘ID" width="110" align="center">
              <template #default="{ row: sub }">
                {{ sub.discId ?? "-" }}
              </template>
            </el-table-column>
            <el-table-column label="光驱ID" width="110" align="center">
              <template #default="{ row: sub }">
                {{ sub.driveId ?? "-" }}
              </template>
            </el-table-column>
            <el-table-column label="错误信息" min-width="200">
              <template #default="{ row: sub }">
                <span v-if="sub.errorMessage" class="err-text">{{ sub.errorMessage }}</span>
                <span v-else>-</span>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </template>
      <template #footer>
        <el-button @click="detailVisible = false">关 闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="taskManage">
import { ref, reactive, computed, onMounted } from "vue";
import { ElMessage, FormInstance, FormRules } from "element-plus";
import { CirclePlus, RefreshRight, View } from "@element-plus/icons-vue";
import {
  getTaskGroupListApi,
  getTaskGroupListByStatusApi,
  getTaskGroupListByTypeApi,
  getTaskGroupChildrenApi,
  createTaskForDeviceApi
} from "@/api/modules/system";

const loading = ref(false);
const tableData = ref<any[]>([]);

const filterStatus = ref("");
const filterType = ref("");

const statusOptions = ["INIT", "READY", "RUNNING", "COMPLETED", "FAILED"];
const typeOptions = ["BURN", "MIGRATE", "CLEANUP", "DEVICE_CONFIG"];

const stats = computed(() => {
  const m: Record<string, number> = {};
  tableData.value.forEach(t => {
    m[t.status] = (m[t.status] || 0) + 1;
  });
  return [
    { val: tableData.value.length, label: "总计", cls: "" },
    { val: m["INIT"] || 0, label: "INIT", cls: "init" },
    { val: m["READY"] || 0, label: "READY", cls: "ready" },
    { val: m["RUNNING"] || 0, label: "RUNNING", cls: "running" },
    { val: m["COMPLETED"] || 0, label: "COMPLETED", cls: "completed" },
    { val: m["FAILED"] || 0, label: "FAILED", cls: "failed" }
  ];
});

const createVisible = ref(false);
const submitLoading = ref(false);
const formRef = ref<FormInstance>();
const form = reactive({ deviceId: 1, taskType: "BURN" });
const formRules: FormRules = {
  deviceId: [{ required: true, message: "请输入设备ID", trigger: "blur" }],
  taskType: [{ required: true, message: "请选择任务类型", trigger: "change" }]
};

const detailVisible = ref(false);
const currentGroup = ref<any>(null);
const detailChildren = ref<any[]>([]);

function typeTag(t: string) {
  const m: Record<string, string> = { BURN: "warning", MIGRATE: "success", CLEANUP: "info", DEVICE_CONFIG: "" };
  return m[t] || "";
}

function statusTag(s: string) {
  const m: Record<string, string> = { INIT: "info", READY: "", RUNNING: "warning", COMPLETED: "success", FAILED: "danger" };
  return m[s] || "info";
}

function subStatusTag(s: string) {
  const m: Record<string, string> = { PENDING: "info", RUNNING: "warning", SUCCESS: "success", FAILED: "danger" };
  return m[s] || "info";
}

async function fetchGroupList() {
  loading.value = true;
  try {
    const res: any = await getTaskGroupListApi();
    const raw: any[] = Array.isArray(res) ? res : res.data || [];
    tableData.value = raw;
    filterStatus.value = "";
    filterType.value = "";
  } finally {
    loading.value = false;
  }
}

async function onExpandChange(row: any, expandedRows: any[]) {
  const expanded = expandedRows.some(r => r.id === row.id);
  if (expanded && !row._children) {
    const res: any = await getTaskGroupChildrenApi(row.id);
    row._children = Array.isArray(res) ? res : res.data || [];
  }
}

async function onFilterChange() {
  loading.value = true;
  try {
    let res: any;
    if (filterStatus.value) {
      res = await getTaskGroupListByStatusApi(filterStatus.value);
    } else if (filterType.value) {
      res = await getTaskGroupListByTypeApi(filterType.value);
    } else {
      res = await getTaskGroupListApi();
    }
    const raw: any[] = Array.isArray(res) ? res : res.data || [];
    tableData.value = raw;
  } finally {
    loading.value = false;
  }
}

function handleAdd() {
  form.deviceId = 1;
  form.taskType = "BURN";
  createVisible.value = true;
}

async function handleSubmit() {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;
  submitLoading.value = true;
  try {
    await createTaskForDeviceApi({ deviceId: form.deviceId, taskType: form.taskType });
    ElMessage.success("任务创建成功");
    createVisible.value = false;
    fetchGroupList();
  } catch {
    // handled by interceptor
  } finally {
    submitLoading.value = false;
  }
}

async function handleView(row: any) {
  currentGroup.value = row;
  const res: any = await getTaskGroupChildrenApi(row.id);
  detailChildren.value = Array.isArray(res) ? res : res.data || [];
  detailVisible.value = true;
}

function resetForm() {
  form.deviceId = 1;
  form.taskType = "BURN";
  formRef.value?.clearValidate();
}

onMounted(() => {
  fetchGroupList();
});
</script>

<style scoped lang="scss">
.table-box {
  padding: 20px;
}

.stats-row {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(120px, 1fr));
  gap: 12px;
  margin-bottom: 20px;
}

.stat-card {
  text-align: center;
  padding: 12px 8px;
  border-radius: 10px;
  background: #f0f2f5;
  transition: transform 0.2s;

  &:hover {
    transform: translateY(-2px);
  }

  .stat-val {
    font-size: 28px;
    font-weight: 700;
    color: #333;
  }

  .stat-label {
    font-size: 12px;
    color: #909399;
    margin-top: 2px;
  }

  &.init {
    background: #e9ecef;
    .stat-val {
      color: #495057;
    }
  }
  &.ready {
    background: #e6f4ff;
    .stat-val {
      color: #1677ff;
    }
  }
  &.running {
    background: #fff7e6;
    .stat-val {
      color: #fa8c16;
    }
  }
  &.completed {
    background: #f6ffed;
    .stat-val {
      color: #52c41a;
    }
  }
  &.failed {
    background: #fff1f0;
    .stat-val {
      color: #ff4d4f;
    }
  }
}

.table-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;

  .header-button-lf,
  .header-button-ri {
    display: flex;
    gap: 8px;
  }
}

.sub-table {
  margin: 8px 0;
}

.sub-task-name {
  font-size: 13px;
  margin-right: 8px;
}

.step-tag {
  font-size: 11px;
}

.err-text {
  color: #ff4d4f;
  font-size: 12px;
}

.detail-sub-section {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid #e4e7ed;
}

.detail-sub-title {
  font-weight: 600;
  font-size: 14px;
  color: #303133;
  margin-bottom: 12px;
}
</style>
