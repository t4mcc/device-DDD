<template>
  <header class="dev-header">
    <div class="dev-header-main">
      <div>
        <h1 class="dev-title">设备管理</h1>
        <p class="dev-subtitle">光存储设备与资源控制台</p>
      </div>
      <div class="dev-header-actions">
        <button class="dev-btn" :disabled="loading" @click="$emit('refresh')">刷新</button>
        <button class="dev-btn" :disabled="loading" @click="$emit('sync')">同步</button>
        <button class="dev-btn primary" @click="$emit('add')">添加设备</button>
      </div>
    </div>
  </header>
</template>

<script setup lang="ts">
defineProps<{ loading?: boolean }>();

defineEmits<{
  refresh: [];
  sync: [];
  add: [];
}>();
</script>

<style scoped>
.dev-header {
  background: var(--next-bg-main-color, #fff);
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  border-radius: 10px;
  padding: 16px 20px;
}
.dev-header-main {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}
.dev-title {
  margin: 0;
  font-size: 20px;
  font-weight: 700;
  color: var(--el-text-color-primary, #303133);
}
.dev-subtitle {
  margin: 4px 0 0;
  font-size: 12px;
  color: var(--el-text-color-secondary, #909399);
}
.dev-header-actions {
  display: flex;
  gap: 8px;
}
.dev-btn {
  border: 1px solid var(--el-border-color, #dcdfe6);
  background: var(--el-fill-color-blank, #fff);
  color: var(--el-text-color-regular, #606266);
  border-radius: 6px;
  padding: 8px 14px;
  cursor: pointer;
  font-size: 13px;
}
.dev-btn:hover:not(:disabled) {
  border-color: var(--el-color-primary, #409eff);
  color: var(--el-color-primary, #409eff);
}
.dev-btn.primary {
  border-color: var(--el-color-primary, #409eff);
  background: var(--el-color-primary, #409eff);
  color: #fff;
}
.dev-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
</style>
