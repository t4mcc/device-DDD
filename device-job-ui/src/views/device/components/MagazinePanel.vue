<template>
  <button
    type="button"
    class="magazine-panel"
    title="双击查看槽位"
    @dblclick="$emit('open', magazine)"
    @keydown.enter.prevent="$emit('open', magazine)"
    @keydown.space.prevent="$emit('open', magazine)"
  >
    <div class="magazine-head">
      <span class="magazine-title">{{ magazine.label }}</span>
      <span class="open-chip" :class="{ open: magazine.open }">{{ magazine.open ? "已拉开" : "已关闭" }}</span>
    </div>
    <div class="magazine-meta">列 {{ magazine.column }} / 层 {{ magazine.layer }} · 双击查看槽位</div>
    <div class="magazine-foot">
      <span>{{ magazine.occupied }} / {{ magazine.total }} 槽位</span>
      <span class="usage-bar">
        <span
          class="usage-fill"
          :style="{ width: magazine.total ? `${(magazine.occupied / magazine.total) * 100}%` : '0%' }"
        ></span>
      </span>
    </div>
  </button>
</template>

<script setup lang="ts">
import type { MagazineView } from "../types";

defineProps<{ magazine: MagazineView }>();

defineEmits<{
  open: [MagazineView];
}>();
</script>

<style scoped>
.magazine-panel {
  display: flex;
  flex-direction: column;
  gap: 5px;
  text-align: left;
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  border-radius: 8px;
  padding: 10px 12px;
  background: var(--next-bg-main-color, #fff);
  cursor: pointer;
}
.magazine-panel:hover {
  border-color: var(--el-color-primary, #409eff);
}
.magazine-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.magazine-title {
  font-size: 13px;
  font-weight: 700;
  color: var(--el-text-color-primary, #303133);
}
.magazine-meta {
  font-size: 10px;
  color: var(--el-text-color-secondary, #909399);
}
.open-chip {
  font-size: 10px;
  color: var(--el-text-color-secondary, #909399);
}
.open-chip.open {
  color: var(--el-color-warning, #e6a23c);
}
.magazine-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  font-size: 10px;
  color: var(--el-text-color-secondary, #909399);
}
.usage-bar {
  width: 72px;
  height: 4px;
  border-radius: 999px;
  background: var(--el-fill-color, #f0f2f5);
  overflow: hidden;
}
.usage-fill {
  display: block;
  height: 100%;
  background: var(--el-color-primary, #409eff);
}
</style>
