<template>
  <div class="robot-card" :class="[statusClass, { selected }]" @click="$emit('click')">
    <div class="robot-image">
      <img :src="robotPlaceholder" :alt="name" />
    </div>
    <div class="robot-info">
      <span class="robot-name">{{ name }}</span>
      <span class="robot-code">{{ code }}</span>
    </div>
    <div class="robot-status">
      <span class="led" :class="statusClass"></span>
      <span class="status-text">{{ statusLabel }}</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from "vue";
import robotPlaceholder from "@/assets/svg/robot-placeholder.svg";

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
    carrying: "携带中",
    busy: "忙碌",
    fault: "故障",
    offline: "离线"
  };
  return map[statusClass.value] || props.status || "空闲";
});
</script>

<style scoped>
.robot-card {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  border-radius: 8px;
  background: var(--next-bg-main-color, #fff);
  cursor: pointer;
}
.robot-card.selected {
  border-color: var(--el-color-primary, #409eff);
}
.robot-image {
  width: 38px;
  height: 38px;
  flex-shrink: 0;
  border-radius: 6px;
  background: var(--el-fill-color-lighter, #fafafa);
  display: flex;
  align-items: center;
  justify-content: center;
}
.robot-image img {
  width: 26px;
  height: 26px;
}
.robot-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
  flex: 1;
  min-width: 0;
}
.robot-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--el-text-color-primary, #303133);
}
.robot-code {
  font-size: 10px;
  color: var(--el-text-color-secondary, #909399);
}
.robot-status {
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
.led.carrying,
.led.busy {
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
