<template>
  <div class="disc-card" :class="{ writable, selected }" @click="$emit('click')">
    <div class="disc-image">
      <img :src="writable ? discRwSvg : discSvg" :alt="code" />
    </div>
    <div class="disc-info">
      <span class="disc-code">{{ code }}</span>
      <span class="disc-meta">{{ model }} · {{ location }}</span>
    </div>
    <span class="disc-badge" :class="[writable ? 'rw' : 'rom', statusClass]">{{ statusLabel }}</span>
  </div>
</template>

<script setup lang="ts">
import { computed } from "vue";
import discSvg from "@/assets/svg/disc-placeholder.svg";
import discRwSvg from "@/assets/svg/disc-rw-placeholder.svg";

const props = defineProps<{
  code: string;
  model?: string;
  location?: string;
  status?: string;
  writable?: boolean;
  selected?: boolean;
}>();

defineEmits<{ click: [] }>();

const statusClass = computed(() => (props.status || "unknown").toLowerCase());

const statusLabel = computed(() => {
  const map: Record<string, string> = {
    UNUSED: "空白",
    WRITING: "写入中",
    FULL: "已写满",
    CLOSED: "已封盘",
    ABNORMAL: "异常",
    UNKNOWN: "未知"
  };
  return map[props.status || "UNKNOWN"] || props.status || "未知";
});
</script>

<style scoped>
.disc-card {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 8px 10px;
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  border-radius: 7px;
  background: var(--next-bg-main-color, #fff);
  cursor: pointer;
}
.disc-card.selected {
  border-color: var(--el-color-primary, #409eff);
}
.disc-image {
  width: 30px;
  height: 30px;
  flex-shrink: 0;
}
.disc-image img {
  width: 100%;
  height: 100%;
}
.disc-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
  flex: 1;
}
.disc-code {
  font-size: 12px;
  font-weight: 600;
  color: var(--el-text-color-primary, #303133);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.disc-meta {
  font-size: 10px;
  color: var(--el-text-color-secondary, #909399);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.disc-badge {
  font-size: 10px;
  padding: 2px 6px;
  border-radius: 999px;
  background: var(--el-fill-color-light, #f5f7fa);
  color: var(--el-text-color-secondary, #909399);
  flex-shrink: 0;
}
.disc-badge.rw {
  color: var(--el-color-success, #67c23a);
}
.disc-badge.abnormal {
  color: var(--el-color-danger, #f56c6c);
}
</style>
