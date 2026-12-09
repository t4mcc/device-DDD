<template>
  <el-tabs v-if="devices.length" class="device-tabs" :model-value="String(modelValue)" @update:model-value="handleChange">
    <el-tab-pane v-for="device in devices" :key="device.id" :name="String(device.id)">
      <template #label>
        <span class="device-tab">
          <span class="device-tab__dot" :class="{ 'is-online': device.online }"></span>
          <span class="device-tab__copy">
            <span class="device-tab__name">{{ device.name }}</span>
            <span class="device-tab__meta">{{ device.model || "—" }}</span>
          </span>
        </span>
      </template>
    </el-tab-pane>
  </el-tabs>
  <div v-else class="device-tabs-empty">暂无设备</div>
</template>

<script setup lang="ts">
import type { TabPaneName } from "element-plus";
import type { DeviceTab } from "../types";

defineProps<{
  devices: DeviceTab[];
  modelValue: number;
}>();

const emit = defineEmits<{
  "update:modelValue": [number];
}>();

function handleChange(name: TabPaneName) {
  emit("update:modelValue", Number(name));
}
</script>

<style scoped>
.device-tabs {
  background: var(--next-bg-main-color, #fff);
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  border-radius: 10px;
  padding: 0 14px;
}
.device-tabs :deep(.el-tabs__header) {
  margin: 0;
}
.device-tabs :deep(.el-tabs__nav-wrap::after) {
  height: 1px;
  background: var(--el-border-color-lighter, #ebeef5);
}
/* 页签只作为设备切换器，内容区由页面统一渲染 */
.device-tabs :deep(.el-tabs__content) {
  display: none;
}
.device-tabs :deep(.el-tabs__active-bar) {
  height: 2px;
  background: var(--el-color-primary, #409eff);
}
.device-tabs :deep(.el-tabs__item) {
  height: 56px;
  padding: 0 18px !important;
  color: var(--el-text-color-secondary, #909399);
}
.device-tabs :deep(.el-tabs__item:hover) {
  color: var(--el-text-color-primary, #303133);
}
.device-tabs :deep(.el-tabs__item.is-active .device-tab__name) {
  color: var(--el-text-color-primary, #303133);
  font-weight: 600;
}
.device-tabs :deep(.el-tabs__nav) {
  gap: 4px;
}
.device-tab {
  display: inline-flex;
  align-items: center;
  gap: 10px;
}
.device-tab__dot {
  flex-shrink: 0;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--el-color-info, #909399);
}
.device-tab__dot.is-online {
  background: var(--el-color-success, #67c23a);
  box-shadow: 0 0 0 3px var(--el-color-success-light-9, #f0f9eb);
}
.device-tab__copy {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}
.device-tab__name {
  max-width: 260px;
  overflow: hidden;
  color: var(--el-text-color-regular, #606266);
  font-size: 13px;
  line-height: 1.1;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.device-tab__meta {
  color: var(--el-text-color-secondary, #909399);
  font-size: 11px;
  line-height: 1.1;
  letter-spacing: 0.03em;
}
.device-tabs-empty {
  color: var(--el-text-color-secondary, #909399);
  font-size: 13px;
  padding: 8px 2px;
}
</style>
