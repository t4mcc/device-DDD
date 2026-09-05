<template>
  <div class="disc-card" :class="{ writable }">
    <div class="disc-image">
      <img v-if="image" :src="image" :alt="discNo" />
      <img v-else :src="writable ? discRwSvg : discSvg" :alt="discNo" />
    </div>
    <div class="disc-info">
      <span class="disc-no">{{ discNo }}</span>
      <span class="disc-type">{{ discType || "-" }}</span>
    </div>
    <span class="disc-badge" :class="writable ? 'rw' : 'rom'">
      {{ writable ? "RW" : "ROM" }}
    </span>
  </div>
</template>

<script setup lang="ts">
import discSvg from "@/assets/svg/disc-placeholder.svg";
import discRwSvg from "@/assets/svg/disc-rw-placeholder.svg";

defineProps<{
  discNo: string;
  discType?: string;
  writable?: boolean;
  image?: string;
}>();
</script>

<style scoped>
.disc-card {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 12px 8px 8px;
  border-radius: 8px;
  background: #0f0d0b;
  border: 1px solid #282420;
  transition: all 0.15s ease;
}
.disc-card:hover {
  border-color: #3a3632;
  background: #141210;
}
.disc-card.writable {
  border-left: 3px solid #c9a84c;
}
.disc-image {
  width: 38px;
  height: 38px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  background: #1a1612;
  overflow: hidden;
}
.disc-image img {
  width: 100%;
  height: 100%;
  object-fit: contain;
}
.disc-info {
  display: flex;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
  flex: 1;
}
.disc-no {
  font-family: "JetBrains Mono", monospace;
  font-size: 11px;
  font-weight: 600;
  color: #e0dbd5;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.disc-type {
  font-size: 10px;
  color: #56504a;
}
.disc-badge {
  font-size: 8px;
  font-weight: 800;
  padding: 2px 6px;
  border-radius: 3px;
  letter-spacing: 0.5px;
  flex-shrink: 0;
}
.disc-badge.rw {
  background: rgba(201, 168, 76, 0.12);
  color: #c9a84c;
}
.disc-badge.rom {
  background: rgba(255, 255, 255, 0.04);
  color: #56504a;
}
</style>
