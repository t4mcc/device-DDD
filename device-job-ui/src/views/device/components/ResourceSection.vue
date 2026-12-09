<template>
  <section class="resource-section" :class="{ 'is-expanded': expanded }">
    <div class="section-head">
      <button type="button" class="section-toggle" :aria-expanded="expanded" @click="toggle">
        <span class="section-chevron" :class="{ 'is-open': expanded }">▶</span>
        <span v-if="$slots.icon" class="section-icon">
          <slot name="icon" />
        </span>
        <span class="section-title">{{ title }}</span>
        <span class="section-count">{{ count }}</span>
        <span class="section-summary">{{ summary }}</span>
      </button>
      <div v-if="$slots.actions" class="section-actions">
        <slot name="actions" />
      </div>
    </div>
    <div v-if="expanded" class="section-body">
      <slot />
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed } from "vue";

const props = defineProps<{
  /** 资源类型标题 */
  title: string;
  /** 数量，例如「4 个」 */
  count: string;
  /** 状态摘要 */
  summary: string;
  /** 是否展开 */
  modelValue: boolean;
}>();

const emit = defineEmits<{
  "update:modelValue": [boolean];
}>();

const expanded = computed(() => props.modelValue);

function toggle() {
  emit("update:modelValue", !props.modelValue);
}
</script>

<style scoped>
.resource-section {
  background: var(--next-bg-main-color, #fff);
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  border-radius: 10px;
  transition: border-color 0.15s ease;
}
.resource-section:hover,
.resource-section.is-expanded {
  border-color: var(--el-border-color-light, #e4e7ed);
}
.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  min-height: 52px;
  padding: 0 16px;
}
.section-toggle {
  display: flex;
  flex: 1;
  align-items: center;
  gap: 10px;
  min-width: 0;
  padding: 14px 0;
  text-align: left;
  cursor: pointer;
  background: none;
  border: none;
}
.section-toggle:focus-visible {
  outline: none;
  text-decoration: underline;
}
.section-chevron {
  color: var(--el-text-color-placeholder, #c0c4cc);
  font-size: 9px;
  transition: transform 0.18s ease;
}
.section-chevron.is-open {
  transform: rotate(90deg);
}
.section-title {
  color: var(--el-text-color-primary, #303133);
  font-size: 14px;
  font-weight: 700;
}
.section-icon {
  display: inline-flex;
  align-items: center;
  color: var(--el-text-color-secondary, #909399);
  font-size: 14px;
}
.section-count {
  color: var(--el-text-color-regular, #606266);
  font-size: 12px;
}
.section-summary {
  overflow: hidden;
  color: var(--el-text-color-secondary, #909399);
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.section-actions {
  flex-shrink: 0;
}
.section-body {
  padding: 0 16px 16px;
}
.section-empty {
  font-size: 12px;
  color: var(--el-text-color-secondary, #909399);
  padding: 8px 0;
}
.resource-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 9px;
}
</style>
