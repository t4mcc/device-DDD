<template>
  <section class="dev-panel overview">
    <div class="panel-head">
      <div>
        <h2 class="panel-title">设备概览</h2>
        <span class="panel-subtitle">{{ device.name }}</span>
      </div>
      <div class="overview-actions">
        <span class="status-chip" :class="device.online ? 'online' : 'offline'">
          {{ device.online ? "在线" : "离线" }}
        </span>
        <span class="status-chip" :class="device.activated ? 'active' : 'inactive'">
          {{ device.activated ? "已激活" : "未激活" }}
        </span>
        <button class="mini-btn" @click="$emit('toggleActivation')">
          {{ device.activated ? "停用" : "激活" }}
        </button>
        <button class="mini-btn danger" @click="$emit('deleteDevice')">删除</button>
      </div>
    </div>

    <div class="overview-grid">
      <div class="overview-item">
        <span>设备 ID</span><strong>{{ device.id }}</strong>
      </div>
      <div class="overview-item">
        <span>型号</span><strong>{{ device.model }}</strong>
      </div>
      <div class="overview-item">
        <span>IP</span><strong>{{ device.ip }}</strong>
      </div>
      <div class="overview-item">
        <span>端口</span><strong>{{ device.port }}</strong>
      </div>
      <div class="overview-item">
        <span>运行状态</span><strong>{{ device.status }}</strong>
      </div>
      <div class="overview-item">
        <span>机械手</span><strong>{{ device.robot?.status || "-" }}</strong>
      </div>
    </div>

    <div class="topology">
      <div class="topology-item">
        <span>列</span><strong>{{ device.topology.columns }}</strong>
      </div>
      <div class="topology-item">
        <span>层</span><strong>{{ device.topology.layers }}</strong>
      </div>
      <div class="topology-item">
        <span>每层盘匣</span><strong>{{ device.topology.magazinesPerLayer }}</strong>
      </div>
      <div class="topology-item">
        <span>每匣槽位</span><strong>{{ device.topology.slotsPerMagazine }}</strong>
      </div>
      <div class="topology-item">
        <span>当前列</span><strong>{{ device.currentColumn }}</strong>
      </div>
      <div class="topology-item">
        <span>转筒状态</span><strong>{{ device.drumStatus }}</strong>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import type { DevicePageModel } from "../types";

defineProps<{ device: DevicePageModel }>();

defineEmits<{
  toggleActivation: [];
  deleteDevice: [];
}>();
</script>

<style scoped>
.dev-panel {
  background: var(--next-bg-main-color, #fff);
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  border-radius: 10px;
  padding: 16px 18px;
}
.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}
.panel-title {
  margin: 0;
  font-size: 15px;
  font-weight: 700;
  color: var(--el-text-color-primary, #303133);
}
.panel-subtitle {
  font-size: 12px;
  color: var(--el-text-color-secondary, #909399);
}
.overview-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}
.status-chip {
  border-radius: 999px;
  padding: 3px 9px;
  font-size: 11px;
  background: var(--el-fill-color-light, #f5f7fa);
  color: var(--el-text-color-secondary, #909399);
}
.status-chip.online,
.status-chip.active {
  color: var(--el-color-success, #67c23a);
  background: var(--el-color-success-light-9, #f0f9eb);
}
.status-chip.offline,
.status-chip.inactive {
  color: var(--el-color-danger, #f56c6c);
  background: var(--el-color-danger-light-9, #fef0f0);
}
.mini-btn {
  border: 1px solid var(--el-border-color, #dcdfe6);
  background: transparent;
  color: var(--el-text-color-regular, #606266);
  border-radius: 5px;
  padding: 4px 10px;
  font-size: 12px;
  cursor: pointer;
}
.mini-btn.danger {
  color: var(--el-color-danger, #f56c6c);
  border-color: var(--el-color-danger-light-5, #fab6b6);
}
.overview-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
  gap: 10px;
}
.overview-item,
.topology-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  border-radius: 7px;
  padding: 8px 10px;
  background: var(--el-fill-color-lighter, #fafafa);
}
.overview-item span,
.topology-item span {
  font-size: 11px;
  color: var(--el-text-color-secondary, #909399);
}
.overview-item strong,
.topology-item strong {
  font-size: 13px;
  color: var(--el-text-color-primary, #303133);
}
.topology {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(110px, 1fr));
  gap: 8px;
  margin-top: 10px;
}
</style>
