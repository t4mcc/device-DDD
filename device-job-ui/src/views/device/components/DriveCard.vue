<template>
  <div class="drive-card" :class="[statusClass, { selected }]" @click="$emit('click')">
    <div class="drive-image">
      <img :src="drivePlaceholder" :alt="name" />
    </div>
    <div class="drive-info">
      <span class="drive-name">{{ name }}</span>
      <span class="drive-code">{{ code }}</span>
    </div>
    <div class="drive-status">
      <span class="led" :class="statusClass"></span>
      <span class="status-text">{{ statusLabel }}</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from "vue";
import drivePlaceholder from "@/assets/svg/drive-placeholder.svg";

const props = defineProps<{
  name: string;
  code: string;
  status?: string;
  selected?: boolean;
}>();

defineEmits<{ click: [] }>();

const statusClass = computed(() => (props.status || "idle").toLowerCase());
const statusLabel = computed(() => {
  const map: Record<string, string> = {
    idle: "空闲",
    busy: "忙碌",
    running: "运行中",
    fault: "故障",
    offline: "离线"
  };
  return map[statusClass.value] || props.status || "空闲";
});
</script>

<style scoped>
.drive-card {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  border-radius: 8px;
  background: var(--next-bg-main-color, #fff);
  cursor: pointer;
}
.drive-card.selected {
  border-color: var(--el-color-primary, #409eff);
}
.drive-image {
  width: 38px;
  height: 38px;
  flex-shrink: 0;
  border-radius: 6px;
  background: var(--el-fill-color-lighter, #fafafa);
  display: flex;
  align-items: center;
  justify-content: center;
}
.drive-image img {
  width: 26px;
  height: 26px;
}
.drive-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
  flex: 1;
  min-width: 0;
}
.drive-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--el-text-color-primary, #303133);
}
.drive-code {
  font-size: 10px;
  color: var(--el-text-color-secondary, #909399);
}
.drive-status {
  display: flex;
  align-items: center;
  gap: 5px;
  flex-shrink: 0;
}
.led {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--el-color-info, #909399);
}
.led.idle {
  background: var(--el-color-success, #67c23a);
}
.led.busy,
.led.running {
  background: var(--el-color-warning, #e6a23c);
}
.led.fault {
  background: var(--el-color-danger, #f56c6c);
}
.status-text {
  font-size: 10px;
  color: var(--el-text-color-secondary, #909399);
}
</style>
