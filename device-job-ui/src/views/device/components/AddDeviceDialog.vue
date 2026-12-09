<template>
  <Teleport to="body">
    <div v-if="visible" class="add-overlay" @click.self="close">
      <div class="add-dialog">
        <header class="add-head">
          <h2>添加设备</h2>
          <button class="add-close" @click="close">×</button>
        </header>
        <div class="add-body">
          <label class="add-field">
            <span>设备名称</span>
            <input v-model="form.deviceName" placeholder="请输入设备名称" />
          </label>
          <label class="add-field">
            <span>IP 地址</span>
            <input v-model="form.ip" placeholder="例如 192.168.1.10" />
          </label>
          <label class="add-field">
            <span>端口</span>
            <input v-model.number="form.port" type="number" min="1" max="65535" />
          </label>
          <div v-if="errorMessage" class="add-error">{{ errorMessage }}</div>
        </div>
        <footer class="add-footer">
          <button class="add-btn" @click="close">取消</button>
          <button class="add-btn primary" :disabled="saving" @click="submit">
            {{ saving ? "提交中..." : "添加" }}
          </button>
        </footer>
      </div>
    </div>
  </Teleport>
</template>

<script setup lang="ts">
import { reactive, ref } from "vue";
import { createDeviceApi } from "@/api/modules/deviceControl";

defineProps<{ visible: boolean }>();

const emit = defineEmits<{
  "update:visible": [boolean];
  saved: [number];
}>();

const saving = ref(false);
const errorMessage = ref("");
const form = reactive({
  deviceName: "",
  ip: "127.0.0.1",
  port: 9000
});

function close() {
  emit("update:visible", false);
}

async function submit() {
  if (!form.ip.trim()) {
    errorMessage.value = "IP 地址不能为空";
    return;
  }
  saving.value = true;
  errorMessage.value = "";
  try {
    const created = await createDeviceApi({
      deviceName: form.deviceName || undefined,
      ip: form.ip.trim(),
      port: Number(form.port)
    });
    emit("update:visible", false);
    if (created?.deviceId) {
      emit("saved", Number(created.deviceId));
    }
  } catch (error: any) {
    errorMessage.value = error?.msg || error?.message || "添加设备失败";
  } finally {
    saving.value = false;
  }
}
</script>

<style scoped>
.add-overlay {
  position: fixed;
  inset: 0;
  z-index: 1100;
  background: rgba(0, 0, 0, 0.4);
  display: flex;
  align-items: center;
  justify-content: center;
}
.add-dialog {
  width: 420px;
  max-width: 92vw;
  background: var(--next-bg-main-color, #fff);
  border-radius: 10px;
  box-shadow: 0 16px 44px rgba(0, 0, 0, 0.18);
  overflow: hidden;
}
.add-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 18px;
  border-bottom: 1px solid var(--el-border-color-lighter, #ebeef5);
}
.add-head h2 {
  margin: 0;
  font-size: 16px;
  color: var(--el-text-color-primary, #303133);
}
.add-close {
  border: none;
  background: transparent;
  font-size: 22px;
  line-height: 1;
  color: var(--el-text-color-secondary, #909399);
  cursor: pointer;
}
.add-body {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 18px;
}
.add-field {
  display: flex;
  flex-direction: column;
  gap: 5px;
  font-size: 12px;
  color: var(--el-text-color-secondary, #909399);
}
.add-field input {
  border: 1px solid var(--el-border-color, #dcdfe6);
  border-radius: 6px;
  padding: 8px 10px;
  font-size: 13px;
  color: var(--el-text-color-primary, #303133);
  background: var(--el-fill-color-blank, #fff);
}
.add-error {
  color: var(--el-color-danger, #f56c6c);
  font-size: 12px;
}
.add-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  padding: 14px 18px;
  border-top: 1px solid var(--el-border-color-lighter, #ebeef5);
}
.add-btn {
  border: 1px solid var(--el-border-color, #dcdfe6);
  background: var(--el-fill-color-blank, #fff);
  color: var(--el-text-color-regular, #606266);
  border-radius: 6px;
  padding: 8px 14px;
  font-size: 13px;
  cursor: pointer;
}
.add-btn.primary {
  border-color: var(--el-color-primary, #409eff);
  background: var(--el-color-primary, #409eff);
  color: #fff;
}
.add-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
</style>
