<template>
  <div class="drive-card" :class="[statusClass, { selected }]" @click="$emit('click')">
    <div class="drive-checkbox">
      <slot></slot>
    </div>
    <div class="drive-image">
      <img v-if="image" :src="image" :alt="name" />
      <img v-else src="@/assets/svg/drive-placeholder.svg" alt="drive" />
    </div>
    <div class="drive-info">
      <span class="drive-name">{{ name }}</span>
      <span class="drive-code">{{ code }}</span>
    </div>
    <div class="drive-status">
      <span class="led" :class="statusClass"></span>
      <span class="status-text">{{ statusLabel }}</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from "vue";

const props = defineProps<{
  name: string;
  code: string;
  status?: string;
  image?: string;
  selected?: boolean;
}>();

defineEmits(["click"]);

const statusClass = computed(() => (props.status || "idle").toLowerCase());
const statusLabel = computed(() => {
  const map: Record<string, string> = {
    idle: "空闲",
    running: "工作中",
    busy: "忙碌",
    fault: "故障",
    online: "在线",
    offline: "离线"
  };
  return map[statusClass.value] || props.status || "空闲";
});
</script>

<style scoped>
.drive-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 14px 12px 12px;
  border-radius: 10px;
  border: 1px solid #282420;
  background: #0f0d0b;
  cursor: pointer;
  transition: all 0.2s ease;
  position: relative;
}
.drive-card:hover {
  border-color: #3a3632;
  background: #141210;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.4);
}
.drive-card.selected {
  border-color: #c9a84c;
  background: rgba(201, 168, 76, 0.06);
  box-shadow:
    0 0 0 1px rgba(201, 168, 76, 0.15),
    0 4px 20px rgba(0, 0, 0, 0.3);
}
.drive-checkbox {
  position: absolute;
  top: 10px;
  left: 10px;
  z-index: 2;
}
.drive-checkbox :deep(input[type="checkbox"]) {
  accent-color: #c9a84c;
  width: 14px;
  height: 14px;
  cursor: pointer;
}
.drive-image {
  width: 100%;
  aspect-ratio: 16 / 10;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #1a1612;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid rgba(255, 255, 255, 0.04);
}
.drive-image img {
  width: 100%;
  height: 100%;
  object-fit: contain;
  padding: 6px;
  opacity: 0.85;
  transition: opacity 0.2s;
}
.drive-card:hover .drive-image img {
  opacity: 1;
}
.drive-info {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  text-align: center;
}
.drive-name {
  font-size: 13px;
  font-weight: 600;
  color: #e0dbd5;
}
.drive-code {
  font-size: 10px;
  font-family: "JetBrains Mono", monospace;
  color: #56504a;
}
.drive-status {
  display: flex;
  align-items: center;
  gap: 6px;
}
.led {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  flex-shrink: 0;
}
.led.idle {
  background: #5ab06a;
  box-shadow: 0 0 6px #5ab06a;
}
.led.running,
.led.busy {
  background: #d9992a;
  box-shadow: 0 0 6px #d9992a;
  animation: pulse 1.5s ease-in-out infinite;
}
.led.fault {
  background: #d9554a;
  box-shadow: 0 0 6px #d9554a;
}
.led.online {
  background: #5ab06a;
  box-shadow: 0 0 6px #5ab06a;
}
.led.offline {
  background: #56504a;
}
.status-text {
  font-size: 10px;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.4px;
}
.drive-card.idle .status-text {
  color: #5ab06a;
}
.drive-card.running .status-text,
.drive-card.busy .status-text {
  color: #d9992a;
}
.drive-card.fault .status-text {
  color: #d9554a;
}
@keyframes pulse {
  0%,
  100% {
    opacity: 1;
  }
  50% {
    opacity: 0.5;
  }
}
</style>
