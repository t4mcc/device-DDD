<template>
  <Teleport to="body">
    <div class="dv-ol" v-if="visible" @click.self="visible = false">
      <div class="dv-mdl">
        <div class="dv-mdl-h">
          <span>添加设备</span>
          <button class="dv-mdl-x" @click="visible = false">
            <svg
              width="16"
              height="16"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="2"
              stroke-linecap="round"
            >
              <path d="M18 6L6 18M6 6l12 12" />
            </svg>
          </button>
        </div>
        <div class="dv-mdl-b">
          <label class="dv-fl"><span>设备名称</span><input v-model="form.deviceName" placeholder="请输入设备名称" /></label>
          <label class="dv-fl"><span>主机地址</span><input v-model="form.host" placeholder="请输入主机地址" /></label>
          <label class="dv-fl"><span>端口号</span><input type="number" v-model.number="form.port" placeholder="8080" /></label>
        </div>
        <div class="dv-mdl-f">
          <button class="dv-btn dv-btn-gh" @click="visible = false">取消</button>
          <button class="dv-btn dv-btn-gold" :disabled="saving" @click="handleSubmit">
            {{ saving ? "提交中…" : "提交" }}
          </button>
        </div>
      </div>
    </div>
    <Transition name="dv-ttf">
      <div v-if="result" class="dv-tt">
        <div class="dv-tt-i">
          <svg
            width="16"
            height="16"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            stroke-width="2.5"
            stroke-linecap="round"
          >
            <path d="M20 6L9 17l-5-5" />
          </svg>
        </div>
        <div class="dv-tt-b">
          <span class="dv-tt-t">添加成功</span
          ><span class="dv-tt-d">设备ID: {{ result.deviceId }} · 任务ID: {{ result.taskId }}</span>
        </div>
        <button class="dv-tt-x" @click="result = null">
          <svg
            width="14"
            height="14"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            stroke-width="2"
            stroke-linecap="round"
          >
            <path d="M18 6L6 18M6 6l12 12" />
          </svg>
        </button>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import { ref, reactive } from "vue";
import { addDeviceApi } from "@/api/modules/system";
import type { System } from "@/api/interface";

const emit = defineEmits<{ saved: [] }>();

const visible = ref(false);
const saving = ref(false);
const result = ref<System.Device.AddResult | null>(null);
const form = reactive<System.Device.AddRequest>({ deviceName: "", host: "", port: 8080 });

function openDialog() {
  form.deviceName = "";
  form.host = "";
  form.port = 8080;
  result.value = null;
  visible.value = true;
}

async function handleSubmit() {
  saving.value = true;
  try {
    const res: any = await addDeviceApi(form);
    result.value = res.data as System.Device.AddResult;
    visible.value = false;
    emit("saved");
  } finally {
    saving.value = false;
  }
}

defineExpose({ openDialog });
</script>

<style scoped>
.dv-ol {
  position: fixed;
  inset: 0;
  z-index: 1000;
  background: rgba(0, 0, 0, 0.6);
  backdrop-filter: blur(10px);
  display: flex;
  align-items: center;
  justify-content: center;
  animation: dvFi 0.15s ease;
}
.dv-mdl {
  background: #141210;
  border: 1px solid #282420;
  border-radius: 10px;
  width: 420px;
  max-width: 92vw;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.5);
  animation: dvSi 0.2s ease;
}
.dv-mdl-h {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18px 22px 0;
  font-size: 16px;
  font-weight: 700;
  color: #e0dbd5;
}
.dv-mdl-x {
  border: none;
  background: none;
  color: #56504a;
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  display: flex;
}
.dv-mdl-x:hover {
  background: rgba(255, 255, 255, 0.04);
  color: #e0dbd5;
}
.dv-mdl-b {
  padding: 18px 22px;
  display: flex;
  flex-direction: column;
  gap: 13px;
}
.dv-mdl-f {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  padding: 0 22px 18px;
}
.dv-fl {
  display: flex;
  flex-direction: column;
  gap: 5px;
}
.dv-fl > span {
  font-size: 11px;
  font-weight: 600;
  color: #56504a;
  text-transform: uppercase;
  letter-spacing: 0.4px;
}
.dv-fl input {
  padding: 8px 11px;
  border: 1px solid #282420;
  border-radius: 5px;
  font-family: inherit;
  font-size: 14px;
  color: #e0dbd5;
  background: #0a0908;
  outline: none;
  transition: border-color 0.15s;
}
.dv-fl input:focus {
  border-color: #c9a84c;
  box-shadow: 0 0 0 3px rgba(201, 168, 76, 0.12);
}
.dv-fl input::placeholder {
  color: #56504a;
}
.dv-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 7px 15px;
  border-radius: 7px;
  border: 1px solid #282420;
  background: #1c1916;
  color: #e0dbd5;
  font-family: inherit;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.15s;
  white-space: nowrap;
  line-height: 1.4;
  outline: none;
}
.dv-btn:hover {
  border-color: #322e29;
  background: #25221e;
}
.dv-btn:active {
  transform: scale(0.97);
}
.dv-btn:disabled {
  opacity: 0.35;
  cursor: not-allowed;
  transform: none;
}
.dv-btn-gold {
  background: #c9a84c;
  color: #0a0908;
  border-color: #c9a84c;
}
.dv-btn-gold:hover {
  background: #dbb956;
  border-color: #dbb956;
  box-shadow: 0 2px 12px rgba(201, 168, 76, 0.25);
}
.dv-btn-gh {
  background: transparent;
  border-color: transparent;
  color: #857e76;
}
.dv-btn-gh:hover {
  background: rgba(255, 255, 255, 0.04);
  color: #e0dbd5;
}
.dv-tt {
  position: fixed;
  bottom: 28px;
  right: 28px;
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 12px 16px;
  background: #141210;
  border: 1px solid #5ab06a;
  border-radius: 10px;
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.5);
  z-index: 2000;
  max-width: 380px;
}
.dv-tt-i {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: rgba(90, 176, 106, 0.12);
  color: #5ab06a;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.dv-tt-b {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.dv-tt-t {
  font-size: 13px;
  font-weight: 700;
  color: #e0dbd5;
}
.dv-tt-d {
  font-size: 11px;
  color: #857e76;
}
.dv-tt-x {
  margin-left: auto;
  border: none;
  background: none;
  color: #56504a;
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  display: flex;
}
.dv-tt-x:hover {
  background: rgba(255, 255, 255, 0.04);
  color: #e0dbd5;
}
.dv-ttf-enter-active,
.dv-ttf-leave-active {
  transition: all 0.25s ease;
}
.dv-ttf-enter-from,
.dv-ttf-leave-to {
  opacity: 0;
  transform: translateY(12px);
}
@keyframes dvFi {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}
@keyframes dvSi {
  from {
    opacity: 0;
    transform: scale(0.94);
  }
  to {
    opacity: 1;
    transform: scale(1);
  }
}
</style>
