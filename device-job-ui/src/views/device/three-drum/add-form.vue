<template>
  <Teleport to="body">
    <div v-if="visible" class="taf-mask" @click.self="close">
      <div class="taf-modal">
        <div class="taf-title">添加设备</div>
        <div v-if="errorMessage" class="taf-error">{{ errorMessage }}</div>
        <label class="taf-field">
          <span>设备名称</span>
          <input v-model="form.deviceName" class="taf-input" placeholder="请输入设备名称" />
        </label>
        <label class="taf-field">
          <span>IP</span>
          <input v-model="form.ip" class="taf-input" placeholder="设备 IP" />
        </label>
        <label class="taf-field">
          <span>端口</span>
          <input v-model.number="form.port" class="taf-input" placeholder="PLC 端口" />
        </label>
        <div class="taf-actions">
          <button class="taf-btn taf-btn-gh" @click="close">取消</button>
          <button class="taf-btn taf-btn-gold" @click="submit">{{ saving ? "提交中..." : "添加" }}</button>
        </div>
      </div>
    </div>
  </Teleport>
</template>

<script setup lang="ts" name="ThreeDrumAddForm">
import { reactive, ref } from "vue";
import { createDeviceApi } from "@/api/modules/deviceControl";

defineProps<{ visible: boolean }>();
const emit = defineEmits<{ "update:visible": [boolean]; saved: [number] }>();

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
  saving.value = true;
  errorMessage.value = "";
  try {
    const created = await createDeviceApi({
      deviceName: form.deviceName,
      ip: form.ip,
      port: form.port
    });
    emit("update:visible", false);
    if (created?.deviceId) {
      emit("saved", Number(created.deviceId));
    }
  } catch (e: unknown) {
    const err = e as { msg?: string; message?: string };
    errorMessage.value = err?.msg || err?.message || "添加设备失败";
  } finally {
    saving.value = false;
  }
}
</script>

<style scoped>
.taf-mask {
  position: fixed;
  inset: 0;
  z-index: 1000;
  background: rgba(0, 0, 0, 0.45);
  display: flex;
  align-items: center;
  justify-content: center;
}
.taf-modal {
  width: 380px;
  max-width: calc(100vw - 32px);
  background: #5a5550;
  border: 1px solid #807870;
  border-radius: 10px;
  padding: 18px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  color: #fff;
  font-family:
    "Instrument Sans",
    system-ui,
    -apple-system,
    sans-serif;
  box-shadow: 0 18px 48px rgba(0, 0, 0, 0.35);
}
.taf-title {
  font-size: 15px;
  font-weight: 700;
}
.taf-field {
  display: flex;
  flex-direction: column;
  gap: 5px;
  font-size: 11px;
  color: #b0b0b0;
}
.taf-input {
  padding: 8px 10px;
  border-radius: 7px;
  border: 1px solid #807870;
  background: #706860;
  color: #fff;
  font-family: inherit;
  font-size: 12px;
  outline: none;
}
.taf-input:focus {
  border-color: #f0d060;
}
.taf-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 4px;
}
.taf-btn {
  padding: 8px 16px;
  border-radius: 7px;
  border: 1px solid #807870;
  background: #706860;
  color: #fff;
  font-family: inherit;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}
.taf-btn-gh {
  background: transparent;
  border-color: transparent;
  color: #e0e0e0;
}
.taf-btn-gh:hover {
  background: rgba(255, 255, 255, 0.06);
}
.taf-btn-gold {
  background: rgba(240, 208, 96, 0.2);
  border-color: transparent;
  color: #f0d060;
}
.taf-btn-gold:hover {
  background: rgba(212, 184, 92, 0.25);
}
.taf-error {
  padding: 8px 10px;
  border: 1px solid #ff7070;
  border-radius: 7px;
  background: rgba(255, 112, 112, 0.2);
  color: #ff7070;
  font-size: 12px;
  font-weight: 600;
}
</style>
