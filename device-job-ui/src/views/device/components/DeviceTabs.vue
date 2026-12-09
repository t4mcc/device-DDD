<template>
  <div class="device-tabs">
    <button
      v-for="device in devices"
      :key="device.id"
      class="device-tab"
      :class="{ active: device.id === modelValue }"
      @click="$emit('update:modelValue', device.id)"
    >
      <span class="tab-dot" :class="{ online: device.online }"></span>
      <span class="tab-main">
        <span class="tab-name">{{ device.name }}</span>
        <span class="tab-meta">{{ device.model || "-" }}</span>
      </span>
    </button>
    <span v-if="!devices.length" class="device-tabs-empty">暂无设备</span>
  </div>
</template>

<script setup lang="ts">
import type { DeviceTab } from "../types";

defineProps<{
  devices: DeviceTab[];
  modelValue: number;
}>();

defineEmits<{
  "update:modelValue": [number];
}>();
</script>

<style scoped>
.device-tabs {
  display: flex;
  gap: 8px;
  overflow-x: auto;
  padding-bottom: 2px;
}
.device-tab {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 180px;
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  background: var(--next-bg-main-color, #fff);
  border-radius: 8px;
  padding: 10px 14px;
  cursor: pointer;
  text-align: left;
}
.device-tab.active {
  border-color: var(--el-color-primary, #409eff);
  box-shadow: 0 0 0 1px var(--el-color-primary-light-7, #b3d8ff) inset;
}
.tab-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--el-color-info, #909399);
}
.tab-dot.online {
  background: var(--el-color-success, #67c23a);
}
.tab-main {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.tab-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--el-text-color-primary, #303133);
}
.tab-meta {
  font-size: 11px;
  color: var(--el-text-color-secondary, #909399);
}
.device-tabs-empty {
  color: var(--el-text-color-secondary, #909399);
  font-size: 13px;
  padding: 8px 2px;
}
</style>
