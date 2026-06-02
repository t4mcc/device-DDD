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
        <el-button :icon="RefreshRight" circle @click="fetchTaskList" />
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

    <el-table v-loading="loading" :data="tableData" border stripe>
      <el-table-column prop="id" label="任务ID" width="180" show-overflow-tooltip />
      <el-table-column prop="taskType" label="任务类型" width="110" align="center">
        <template #default="{ row }">
          <el-tag :type="typeTag(row.taskType)" size="small">{{ row.taskType }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="statusTag(row.status)" size="small">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="step" label="当前步骤" min-width="150" show-overflow-tooltip />
      <el-table-column prop="stepStatus" label="步骤状态" width="90" align="center" />
      <el-table-column prop="deviceId" label="设备ID" width="160" show-overflow-tooltip />
      <el-table-column prop="discId" label="光盘ID" width="160" show-overflow-tooltip />
      <el-table-column prop="driveId" label="光驱ID" width="160" show-overflow-tooltip />
      <el-table-column prop="errorCode" label="错误码" width="110" show-overflow-tooltip />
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

    <el-dialog v-model="detailVisible" title="任务详情" width="650px" :close-on-click-modal="false">
      <el-descriptions :column="2" border v-if="currentTask">
        <el-descriptions-item label="任务ID" :span="2">{{ currentTask.id }}</el-descriptions-item>
        <el-descriptions-item label="任务类型">
          <el-tag :type="typeTag(currentTask.taskType)" size="small">{{ currentTask.taskType }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="statusTag(currentTask.status)" size="small">{{ currentTask.status }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="当前步骤">{{ currentTask.step || "-" }}</el-descriptions-item>
        <el-descriptions-item label="步骤状态">{{ currentTask.stepStatus || "-" }}</el-descriptions-item>
        <el-descriptions-item label="设备ID">{{ currentTask.deviceId || "-" }}</el-descriptions-item>
        <el-descriptions-item label="光盘ID">{{ currentTask.discId || "-" }}</el-descriptions-item>
        <el-descriptions-item label="光驱ID">{{ currentTask.driveId || "-" }}</el-descriptions-item>
        <el-descriptions-item label="已重试次数"
          >{{ currentTask.retryCount ?? "-" }} / {{ currentTask.maxRetryCount ?? "-" }}</el-descriptions-item
        >
        <el-descriptions-item label="错误码">{{ currentTask.errorCode || "-" }}</el-descriptions-item>
        <el-descriptions-item label="错误信息" :span="2">{{ currentTask.errorMessage || "-" }}</el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ currentTask.createTime || "-" }}</el-descriptions-item>
        <el-descriptions-item label="更新时间">{{ currentTask.updateTime || "-" }}</el-descriptions-item>
      </el-descriptions>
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
import { getTaskListApi, getTaskListByStatusApi, getTaskListByTypeApi, createTaskForDeviceApi } from "@/api/modules/system";
import type { System } from "@/api/interface";

const loading = ref(false);
const tableData = ref<System.Task.ResTask[]>([]);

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
const currentTask = ref<System.Task.ResTask | null>(null);

function typeTag(t: string) {
  const m: Record<string, string> = { BURN: "warning", MIGRATE: "success", CLEANUP: "info", DEVICE_CONFIG: "" };
  return m[t] || "";
}

function statusTag(s: string) {
  const m: Record<string, string> = { INIT: "info", READY: "", RUNNING: "warning", COMPLETED: "success", FAILED: "danger" };
  return m[s] || "info";
}

async function fetchTaskList() {
  loading.value = true;
  try {
    const res: any = await getTaskListApi();
    tableData.value = Array.isArray(res) ? res : res.data || [];
    filterStatus.value = "";
    filterType.value = "";
  } finally {
    loading.value = false;
  }
}

async function onFilterChange() {
  loading.value = true;
  try {
    let res: any;
    if (filterStatus.value) {
      res = await getTaskListByStatusApi(filterStatus.value);
    } else if (filterType.value) {
      res = await getTaskListByTypeApi(filterType.value);
    } else {
      res = await getTaskListApi();
    }
    tableData.value = Array.isArray(res) ? res : res.data || [];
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
    fetchTaskList();
  } catch {
    // handled by interceptor
  } finally {
    submitLoading.value = false;
  }
}

function handleView(row: System.Task.ResTask) {
  currentTask.value = row;
  detailVisible.value = true;
}

function resetForm() {
  form.deviceId = 1;
  form.taskType = "BURN";
  formRef.value?.clearValidate();
}

onMounted(() => {
  fetchTaskList();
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
</style>
