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
        <div class="simple-dtl-b" v-if="group">
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="任务ID" :span="2">{{ group.id }}</el-descriptions-item>
            <el-descriptions-item label="任务名称" :span="2">{{ group.taskName }}</el-descriptions-item>
            <el-descriptions-item label="类型">
              <el-tag :type="typeTag(group.taskType)" size="small">{{ group.taskType }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag :type="statusTag(group.status)" size="small">{{ group.status }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="设备ID">{{ group.deviceId || "-" }}</el-descriptions-item>
            <el-descriptions-item label="光盘ID">{{ group.discId ?? "-" }}</el-descriptions-item>
            <el-descriptions-item label="光驱ID">{{ group.driveId ?? "-" }}</el-descriptions-item>
            <el-descriptions-item label="创建时间">{{ group.createTime || "-" }}</el-descriptions-item>
            <el-descriptions-item label="更新时间">{{ group.updateTime || "-" }}</el-descriptions-item>
          </el-descriptions>
        </div>
        <div class="simple-dtl-f">
          <el-button @click="visible = false">关 闭</el-button>
        </div>
      </div>
    </div>
  </Teleport>
</template>

<script setup lang="ts">
import { ref } from "vue";

const visible = ref(false);
const group = ref<any>(null);

function openDialog(row: any) {
  group.value = row;
  visible.value = true;
}

function typeTag(t: string) {
  const m: Record<string, string> = { BURN: "warning", MIGRATE: "success", CLEANUP: "info", DEVICE_CONFIG: "" };
  return m[t] || "";
}
function statusTag(s: string) {
  const m: Record<string, string> = { INIT: "info", READY: "", RUNNING: "warning", COMPLETED: "success", FAILED: "danger" };
  return m[s] || "info";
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
  width: 600px;
  max-width: 92vw;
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
.simple-dtl-f {
  display: flex;
  justify-content: flex-end;
  padding: 0 20px 16px;
}
</style>
