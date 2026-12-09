<template>
  <section class="device-stats">
    <div v-for="item in items" :key="item.label" class="stat-card">
      <span class="stat-value">{{ item.value }}</span>
      <span class="stat-label">{{ item.label }}</span>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed } from "vue";
import type { DeviceStatsModel } from "../types";

const props = defineProps<{ stats: DeviceStatsModel }>();

const items = computed(() => [
  { label: "盘匣", value: props.stats.magazineCount },
  { label: "槽位总数", value: props.stats.slotTotal },
  { label: "已占用", value: props.stats.slotOccupied },
  { label: "空闲槽位", value: props.stats.slotFree },
  { label: "光盘", value: props.stats.discCount },
  { label: "光驱", value: props.stats.driveCount },
  { label: "机械手", value: props.stats.robotStatus }
]);
</script>

<style scoped>
.device-stats {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(110px, 1fr));
  gap: 10px;
}
.stat-card {
  display: flex;
  flex-direction: column;
  gap: 4px;
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  background: var(--next-bg-main-color, #fff);
  border-radius: 9px;
  padding: 12px 14px;
}
.stat-value {
  font-size: 20px;
  font-weight: 700;
  color: var(--el-text-color-primary, #303133);
}
.stat-label {
  font-size: 11px;
  color: var(--el-text-color-secondary, #909399);
}
</style>
