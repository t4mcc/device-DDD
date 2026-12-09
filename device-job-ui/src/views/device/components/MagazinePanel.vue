<template>
  <div class="magazine-panel">
    <div class="magazine-head">
      <div>
        <span class="magazine-title">{{ magazine.label }}</span>
        <span class="magazine-meta">{{ magazine.occupied }} / {{ magazine.total }} 槽位</span>
      </div>
      <span class="open-chip" :class="{ open: magazine.open }">{{ magazine.open ? "已拉开" : "已关闭" }}</span>
    </div>
    <div class="slot-grid">
      <button
        v-for="slot in magazine.slots"
        :key="slot.index"
        class="slot"
        :class="{ occupied: slot.discId != null }"
        @click="$emit('select', { kind: 'magazine', id: magazine.id })"
      >
        <span class="slot-index">{{ slot.index }}</span>
        <span class="slot-disc">{{ slot.discId == null ? "空" : `盘 ${slot.discId}` }}</span>
      </button>
    </div>
    <div v-if="!magazine.slots.length" class="magazine-empty">暂无槽位信息</div>
  </div>
</template>

<script setup lang="ts">
import type { MagazineView } from "../types";

defineProps<{ magazine: MagazineView }>();

defineEmits<{
  select: [{ kind: "magazine"; id: number }];
}>();
</script>

<style scoped>
.magazine-panel {
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  border-radius: 8px;
  padding: 10px 12px;
  background: var(--next-bg-main-color, #fff);
}
.magazine-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 8px;
}
.magazine-title {
  font-size: 13px;
  font-weight: 700;
  color: var(--el-text-color-primary, #303133);
}
.magazine-meta {
  margin-left: 8px;
  font-size: 11px;
  color: var(--el-text-color-secondary, #909399);
}
.open-chip {
  font-size: 11px;
  color: var(--el-text-color-secondary, #909399);
}
.open-chip.open {
  color: var(--el-color-warning, #e6a23c);
}
.slot-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(58px, 1fr));
  gap: 6px;
}
.slot {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  background: var(--el-fill-color-lighter, #fafafa);
  border-radius: 5px;
  padding: 5px 3px;
  cursor: pointer;
}
.slot.occupied {
  border-color: var(--el-color-success-light-5, #b3e19d);
  background: var(--el-color-success-light-9, #f0f9eb);
}
.slot-index {
  font-size: 10px;
  color: var(--el-text-color-placeholder, #c0c4cc);
}
.slot-disc {
  font-size: 10px;
  color: var(--el-text-color-regular, #606266);
}
.magazine-empty {
  font-size: 12px;
  color: var(--el-text-color-secondary, #909399);
}
</style>
