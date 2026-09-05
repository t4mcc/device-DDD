<template>
  <div class="robot-card" :class="statusClass">
    <div class="robot-image">
      <img v-if="image" :src="image" :alt="name" />
      <img v-else src="@/assets/svg/robot-placeholder.svg" alt="robot" />
    </div>
    <div class="robot-led" :class="statusClass"></div>
    <div class="robot-info">
      <span class="robot-name">{{ name }}</span>
      <span class="robot-code">{{ code }}</span>
    </div>
    <div class="robot-status">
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
}>();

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
.robot-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 14px 12px 12px;
  border-radius: 10px;
  border: 1px solid #282420;
  background: #0f0d0b;
  transition: all 0.2s ease;
  position: relative;
}
.robot-card:hover {
  border-color: #3a3632;
  background: #141210;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.4);
}
.robot-image {
  width: 80px;
  height: 80px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #1a1612;
  border: 1px solid rgba(255, 255, 255, 0.04);
  overflow: hidden;
}
.robot-image img {
  width: 100%;
  height: 100%;
  object-fit: contain;
  opacity: 0.85;
  transition: opacity 0.2s;
}
.robot-card:hover .robot-image img {
  opacity: 1;
}
.robot-led {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}
.robot-led.idle {
  background: #5ab06a;
  box-shadow: 0 0 6px #5ab06a;
}
.robot-led.running,
.robot-led.busy {
  background: #d9992a;
  box-shadow: 0 0 6px #d9992a;
  animation: pulse 1.5s ease-in-out infinite;
}
.robot-led.fault {
  background: #d9554a;
  box-shadow: 0 0 6px #d9554a;
}
.robot-led.online {
  background: #5ab06a;
  box-shadow: 0 0 6px #5ab06a;
}
.robot-led.offline {
  background: #56504a;
}
.robot-info {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  text-align: center;
}
.robot-name {
  font-size: 13px;
  font-weight: 600;
  color: #e0dbd5;
}
.robot-code {
  font-size: 10px;
  font-family: "JetBrains Mono", monospace;
  color: #56504a;
}
.robot-status {
  display: flex;
  align-items: center;
  gap: 6px;
}
.status-text {
  font-size: 10px;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.4px;
}
.robot-card.idle .status-text {
  color: #5ab06a;
}
.robot-card.running .status-text,
.robot-card.busy .status-text {
  color: #d9992a;
}
.robot-card.fault .status-text {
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
