<template>
  <div class="magazine-explorer">
    <section v-for="column in columns" :key="column.index" class="explorer-group">
      <button
        type="button"
        class="explorer-toggle column-toggle"
        :class="{ 'is-open': isColumnOpen(column.index) }"
        :aria-expanded="isColumnOpen(column.index)"
        @click="toggleColumn(column.index)"
      >
        <span class="chevron" :class="{ 'is-open': isColumnOpen(column.index) }">▶</span>
        <span class="group-title">第 {{ column.index }} 列</span>
        <span class="group-meta">{{ column.layers.length }} 层 · 每层 {{ magazinesPerLayer(column) }} 匣</span>
      </button>

      <div v-if="isColumnOpen(column.index)" class="layer-list">
        <section v-for="layer in column.layers" :key="layer.index" class="explorer-layer">
          <button
            type="button"
            class="explorer-toggle layer-toggle"
            :class="{ 'is-open': isLayerOpen(column.index, layer.index) }"
            :aria-expanded="isLayerOpen(column.index, layer.index)"
            @click="toggleLayer(column.index, layer.index)"
          >
            <span class="chevron" :class="{ 'is-open': isLayerOpen(column.index, layer.index) }">▶</span>
            <span class="layer-title">第 {{ layer.index }} 层</span>
            <span class="group-meta">{{ layer.magazines.length }} 匣</span>
          </button>

          <div v-if="isLayerOpen(column.index, layer.index)" class="magazine-grid">
            <MagazinePanel
              v-for="magazine in layer.magazines"
              :key="magazine.id"
              :magazine="magazine"
              @open="$emit('open', $event)"
            />
          </div>
        </section>
      </div>
    </section>

    <div v-if="!columns.length" class="explorer-empty">当前设备暂无盘匣</div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from "vue";
import MagazinePanel from "./MagazinePanel.vue";
import type { DeviceColumnView, MagazineView } from "../types";

const props = defineProps<{
  columns: DeviceColumnView[];
  deviceId: number;
}>();

defineEmits<{
  open: [MagazineView];
}>();

const activeColumn = ref<number | null>(null);
const activeLayer = ref<number | null>(null);

function isColumnOpen(index: number) {
  return activeColumn.value === index;
}

function isLayerOpen(columnIndex: number, layerIndex: number) {
  return activeColumn.value === columnIndex && activeLayer.value === layerIndex;
}

function magazinesPerLayer(column: DeviceColumnView) {
  return column.layers.reduce((max, layer) => Math.max(max, layer.magazines.length), 0);
}

function reset() {
  const firstColumn = props.columns[0];
  activeColumn.value = firstColumn?.index ?? null;
  activeLayer.value = firstColumn?.layers[0]?.index ?? null;
}

function ensureValid() {
  const column = props.columns.find(item => item.index === activeColumn.value);
  if (!column) {
    reset();
    return;
  }
  if (!column.layers.some(layer => layer.index === activeLayer.value)) {
    activeLayer.value = column.layers[0]?.index ?? null;
  }
}

function toggleColumn(index: number) {
  if (activeColumn.value === index) {
    activeColumn.value = null;
    activeLayer.value = null;
    return;
  }
  activeColumn.value = index;
  const column = props.columns.find(item => item.index === index);
  activeLayer.value = column?.layers[0]?.index ?? null;
}

function toggleLayer(columnIndex: number, layerIndex: number) {
  if (activeColumn.value !== columnIndex) {
    activeColumn.value = columnIndex;
    activeLayer.value = layerIndex;
    return;
  }
  activeLayer.value = activeLayer.value === layerIndex ? null : layerIndex;
}

watch(() => props.deviceId, reset, { immediate: true });
watch(() => props.columns, ensureValid);
</script>

<style scoped>
.magazine-explorer {
  display: flex;
  flex-direction: column;
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  border-radius: 8px;
  overflow: hidden;
}
.explorer-group + .explorer-group {
  border-top: 1px solid var(--el-border-color-lighter, #ebeef5);
}
.explorer-toggle {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  border: none;
  background: transparent;
  text-align: left;
  cursor: pointer;
}
.explorer-toggle:hover {
  background: var(--el-fill-color-lighter, #fafafa);
}
.column-toggle {
  padding: 11px 12px;
}
.layer-toggle {
  padding: 8px 12px 8px 10px;
}
.chevron {
  flex-shrink: 0;
  font-size: 9px;
  color: var(--el-text-color-placeholder, #c0c4cc);
  transition: transform 0.18s ease;
}
.chevron.is-open {
  transform: rotate(90deg);
}
.group-title {
  font-size: 13px;
  font-weight: 700;
  color: var(--el-text-color-primary, #303133);
}
.layer-title {
  font-size: 12px;
  font-weight: 600;
  color: var(--el-text-color-regular, #606266);
}
.group-meta {
  font-size: 11px;
  color: var(--el-text-color-secondary, #909399);
}
.layer-list {
  padding: 0 12px 6px 22px;
  background: var(--el-fill-color-lighter, #fafafa);
}
.explorer-layer + .explorer-layer {
  border-top: 1px dashed var(--el-border-color-lighter, #ebeef5);
}
.magazine-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  gap: 9px;
  padding: 4px 0 12px 18px;
}
.explorer-empty {
  padding: 10px 12px;
  font-size: 12px;
  color: var(--el-text-color-secondary, #909399);
}
</style>
