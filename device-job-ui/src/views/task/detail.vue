<template>
  <Teleport to="body">
    <div class="dv-ol" v-if="visible" @click.self="visible = false">
      <div class="simple-dtl">
        <div class="simple-dtl-h">
          <span>任务详情</span>
          <button class="simple-dtl-x" @click="visible = false">
            <svg
              width="16"
              height="16"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="2"
              stroke-linecap="round"
            >
              <path d="M18 6L6 18M6 6l12 12" />
            </svg>
          </button>
        </div>
        <div class="simple-dtl-b" v-if="loading">
          <div class="simple-dtl-state">加载中...</div>
        </div>
        <div class="simple-dtl-b" v-else-if="errorMessage">
          <div class="simple-dtl-state err">{{ errorMessage }}</div>
        </div>
        <div class="simple-dtl-b" v-else-if="detail">
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="任务ID">{{ detail.task.taskId }}</el-descriptions-item>
            <el-descriptions-item label="任务编码">{{ detail.task.taskCode || "-" }}</el-descriptions-item>
            <el-descriptions-item label="类型">
              <el-tag :type="typeTag(detail.task.taskType)" size="small">{{ typeLabel(detail.task.taskType) }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag :type="statusTag(detail.task.status)" size="small">{{ statusLabel(detail.task.status) }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="创建时间">{{ formatTime(detail.task.createTime) }}</el-descriptions-item>
            <el-descriptions-item label="更新时间">{{ formatTime(detail.task.updateTime) }}</el-descriptions-item>
          </el-descriptions>

          <div class="simple-dtl-sec">任务参数</div>
          <div v-if="!specRows.length" class="simple-dtl-state">无任务参数</div>
          <table v-else class="simple-dtl-tbl simple-dtl-param">
            <tbody>
              <tr v-for="row in specRows" :key="row.key">
                <th>{{ row.key }}</th>
                <td>{{ row.value }}</td>
              </tr>
            </tbody>
          </table>

          <div v-if="detail.task.errorCode || detail.task.errorReason" class="simple-dtl-err">
            <div>错误码：{{ detail.task.errorCode || "-" }}</div>
            <div>失败原因：{{ detail.task.errorReason || "-" }}</div>
          </div>

          <div class="simple-dtl-sec">流程记录</div>
          <div v-if="!detail.processes.length" class="simple-dtl-state">暂无流程记录</div>
          <table v-else class="simple-dtl-tbl">
            <thead>
              <tr>
                <th>流程ID</th>
                <th>类型</th>
                <th>状态</th>
                <th>流程参数</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="p in detail.processes" :key="p.processId">
                <td>{{ p.processId }}</td>
                <td>{{ typeLabel(p.processType) }}</td>
                <td>{{ statusLabel(p.status) }}</td>
                <td>{{ processSpecSummary(p) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <div class="simple-dtl-f">
          <el-button @click="visible = false">关 闭</el-button>
        </div>
      </div>
    </div>
  </Teleport>
</template>

<script setup lang="ts">
import { computed, ref } from "vue";
import { getTaskDetailApi } from "@/api/modules/taskControl";
import type { TaskDetailVO, TaskProcessVO } from "@/api/interface/deviceControl";

const visible = ref(false);
const loading = ref(false);
const errorMessage = ref("");
const detail = ref<TaskDetailVO | null>(null);

const TYPE_LABELS: Record<string, string> = {
  BURN: "刻录",
  SCAN: "扫描",
  MIGRATE: "回迁",
  MOVE: "移盘",
  OPEN_MAGAZINE: "拉开盘匣",
  CLOSE_MAGAZINE: "关闭盘匣",
  PICK_DISC: "机械手取盘",
  PLACE_DISC: "机械手放盘",
  EJECT_TRAY: "弹出抽片",
  RETRACT_TRAY: "收回抽片",
  ROTATE_DRUM: "转筒旋转",
  HOME_DRUM: "转筒归位",
  MOVE_ROBOT_ARM: "机械手移动",
  HOME_ROBOT_ARM: "机械手归位",
  CLEAR_ROBOT_FAULT: "清除机械手故障",
  CLEAR_DRIVE_FAULT: "清除光驱故障",
  CLEAN: "文件清理"
};

const STATUS_LABELS: Record<string, string> = {
  PENDING: "待调度",
  RUNNING: "执行中",
  SUCCESS: "成功",
  FAILED: "失败",
  CANCELLED: "已取消"
};

const specRows = computed(() => {
  const params = detail.value?.task.spec?.params;
  if (!params) return [];
  return Object.entries(params).map(([key, value]) => ({
    key,
    value: value === null || value === undefined ? "-" : typeof value === "object" ? JSON.stringify(value) : String(value)
  }));
});

async function openDialog(taskId: number) {
  visible.value = true;
  loading.value = true;
  errorMessage.value = "";
  detail.value = null;
  try {
    detail.value = await getTaskDetailApi(taskId);
  } catch (error: any) {
    errorMessage.value = error?.msg || "任务不存在或加载失败";
  } finally {
    loading.value = false;
  }
}

function typeLabel(value: string) {
  return TYPE_LABELS[value] || value;
}

function statusLabel(value: string) {
  return STATUS_LABELS[value] || value;
}

function processSpecSummary(row: TaskProcessVO) {
  const spec = row.spec;
  if (!spec || !spec.params) return "无流程参数";
  const p = spec.params;
  switch (spec.type) {
    case "BURN":
    case "FETCH":
      return `盘 ${p.discId ?? "-"} / 驱 ${p.driveId ?? "-"} / 逻辑盘 ${p.logicalDiscId ?? "-"}`;
    case "SCAN":
      return `盘 ${p.discId ?? "-"} / 驱 ${p.driveId ?? "-"}`;
    case "MOVE":
      return `盘 ${p.discId ?? "-"} / 设备 ${p.deviceId ?? "-"} / ${p.sourceLocation ?? "-"} -> ${p.targetLocation ?? "-"}`;
    case "FLIP":
      return `盘 ${p.discId ?? "-"} / 面 ${p.side ?? "-"}`;
    default:
      return "无流程参数";
  }
}

function typeTag(value: string): "success" | "warning" | "info" | "primary" | "danger" {
  const map: Record<string, "success" | "warning" | "info" | "primary" | "danger"> = {
    BURN: "warning",
    SCAN: "success",
    MIGRATE: "success",
    MOVE: "info",
    CLEAN: "info"
  };
  return map[value] || "info";
}

function statusTag(value: string): "success" | "warning" | "info" | "primary" | "danger" {
  const map: Record<string, "success" | "warning" | "info" | "primary" | "danger"> = {
    PENDING: "info",
    RUNNING: "warning",
    SUCCESS: "success",
    FAILED: "danger",
    CANCELLED: "info"
  };
  return map[value] || "info";
}

function formatTime(value?: string | null) {
  if (!value) return "-";
  return String(value).replace("T", " ").slice(0, 19);
}

defineExpose({ openDialog });
</script>

<style scoped>
.dv-ol {
  position: fixed;
  inset: 0;
  z-index: 1000;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
}
.simple-dtl {
  background: #fff;
  border-radius: 8px;
  width: 760px;
  max-width: 94vw;
  max-height: 88vh;
  overflow-y: auto;
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.25);
}
.simple-dtl-h {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px 0;
  font-size: 16px;
  font-weight: 700;
  color: #303133;
}
.simple-dtl-x {
  border: none;
  background: none;
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  color: #999;
}
.simple-dtl-x:hover {
  background: #f0f2f5;
  color: #333;
}
.simple-dtl-b {
  padding: 16px 20px;
}
.simple-dtl-state {
  padding: 12px 0;
  color: #909399;
  font-size: 13px;
}
.simple-dtl-state.err {
  color: #f56c6c;
}
.simple-dtl-err {
  margin-top: 14px;
  padding: 10px 12px;
  border-radius: 6px;
  background: #fef0f0;
  color: #f56c6c;
  font-size: 13px;
  line-height: 1.7;
}
.simple-dtl-sec {
  margin-top: 18px;
  margin-bottom: 8px;
  font-size: 14px;
  font-weight: 700;
  color: #303133;
}
.simple-dtl-tbl {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
}
.simple-dtl-tbl th,
.simple-dtl-tbl td {
  border: 1px solid #ebeef5;
  padding: 7px 9px;
  text-align: left;
  color: #606266;
}
.simple-dtl-tbl th {
  background: #fafafa;
  color: #909399;
  font-weight: 600;
}
.simple-dtl-param th {
  width: 160px;
}
.simple-dtl-f {
  display: flex;
  justify-content: flex-end;
  padding: 0 20px 16px;
}
</style>
