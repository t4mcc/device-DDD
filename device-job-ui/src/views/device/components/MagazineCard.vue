<template>
  <div class="magazine-card">
    <div class="magazine-header" @click="toggle">
      <svg
        class="chevron"
        :class="{ open }"
        width="10"
        height="10"
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        stroke-width="2.5"
        stroke-linecap="round"
      >
        <polyline points="9 18 15 12 9 6" />
      </svg>
      <div class="magazine-image">
        <img v-if="image" :src="image" :alt="name" />
        <img v-else src="@/assets/svg/magazine-placeholder.svg" alt="magazine" />
      </div>
      <div class="magazine-info">
        <span class="magazine-name">{{ name }}</span>
        <span class="magazine-meta">{{ code }} · {{ discCount }} 张</span>
      </div>
    </div>
    <div v-show="open" class="magazine-discs">
      <slot></slot>
      <div v-if="!discCount" class="magazine-empty">暂无光盘</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from "vue";

defineProps<{
  name: string;
  code: string;
  discCount: number;
  image?: string;
}>();

const open = ref(false);
function toggle() {
  open.value = !open.value;
}
</script>

<style scoped>
.magazine-card {
  background: #0f0d0b;
  border: 1px solid #282420;
  border-radius: 10px;
  overflow: hidden;
  transition: border-color 0.15s;
}
.magazine-card:hover {
  border-color: #3a3632;
}
.magazine-header {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 14px;
  cursor: pointer;
  user-select: none;
  transition: background 0.12s;
}
.magazine-header:hover {
  background: rgba(255, 255, 255, 0.02);
}
.chevron {
  color: #56504a;
  transition: transform 0.2s ease;
  flex-shrink: 0;
}
.chevron.open {
  transform: rotate(90deg);
}
.magazine-image {
  width: 48px;
  height: 36px;
  border-radius: 5px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  background: #1a1612;
  border: 1px solid rgba(255, 255, 255, 0.04);
  overflow: hidden;
}
.magazine-image img {
  width: 100%;
  height: 100%;
  object-fit: contain;
  opacity: 0.8;
}
.magazine-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.magazine-name {
  font-size: 13px;
  font-weight: 600;
  color: #e0dbd5;
}
.magazine-meta {
  font-size: 11px;
  color: #56504a;
}
.magazine-discs {
  padding: 6px 14px 12px 34px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.magazine-empty {
  padding: 12px;
  text-align: center;
  color: #56504a;
  font-size: 12px;
}
</style>
