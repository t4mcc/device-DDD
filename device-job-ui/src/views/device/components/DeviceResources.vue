<template>
  <div class="device-resources">
    <section class="resource-section">
      <div class="section-head">
        <h2>盘匣与槽位</h2>
        <span>{{ device.magazines.length }} 个盘匣</span>
      </div>
      <div class="magazine-grid">
        <MagazinePanel
          v-for="magazine in device.magazines"
          :key="magazine.id"
          :magazine="magazine"
          @select="handleMagazineSelect"
        />
      </div>
      <div v-if="!device.magazines.length" class="section-empty">暂无盘匣</div>
    </section>

    <section class="resource-section">
      <div class="section-head">
        <h2>光驱</h2>
        <span>{{ device.drives.length }} 个光驱</span>
      </div>
      <div class="resource-grid">
        <DriveCard
          v-for="drive in device.drives"
          :key="drive.id"
          :name="drive.label"
          :code="drive.discId == null ? '无盘' : `盘 ${drive.discId}`"
          :status="drive.status"
          :selected="isSelected('drive', drive.id)"
          @click="$emit('select', { kind: 'drive', id: drive.id, deviceId: device.id })"
        />
      </div>
      <div v-if="!device.drives.length" class="section-empty">暂无光驱</div>
    </section>

    <section class="resource-section">
      <div class="section-head">
        <h2>机械手</h2>
      </div>
      <div class="resource-grid">
        <RobotCard
          v-if="device.robot"
          name="机械手"
          :code="device.robot.carryingDiscId == null ? '空手' : `携带盘 ${device.robot.carryingDiscId}`"
          :status="device.robot.status"
          :selected="isSelected('robot', device.id)"
          @click="$emit('select', { kind: 'robot', id: device.id, deviceId: device.id })"
        />
      </div>
      <div v-if="!device.robot" class="section-empty">暂无机械手</div>
    </section>

    <section class="resource-section">
      <div class="section-head">
        <h2>光盘</h2>
        <span>{{ device.discs.length }} 张</span>
      </div>
      <div class="disc-grid">
        <DiscCard
          v-for="disc in device.discs"
          :key="disc.id"
          :code="disc.code"
          :model="disc.model"
          :location="disc.location"
          :status="disc.status"
          :writable="disc.status === 'UNUSED' || disc.status === 'WRITING'"
          :selected="isSelected('disc', disc.id)"
          @click="$emit('select', { kind: 'disc', id: disc.id, deviceId: device.id })"
        />
      </div>
      <div v-if="!device.discs.length" class="section-empty">暂无光盘</div>
    </section>
  </div>
</template>

<script setup lang="ts">
import DiscCard from "./DiscCard.vue";
import DriveCard from "./DriveCard.vue";
import MagazinePanel from "./MagazinePanel.vue";
import RobotCard from "./RobotCard.vue";
import type { DevicePageModel, ResourceKind, ResourceSelection } from "../types";

const props = defineProps<{
  device: DevicePageModel;
  selection?: ResourceSelection | null;
}>();

const emit = defineEmits<{
  select: [ResourceSelection];
}>();

function isSelected(kind: ResourceKind, id: number) {
  return props.selection?.kind === kind && props.selection?.id === id;
}

function handleMagazineSelect(payload: { kind: "magazine"; id: number }) {
  emit("select", { ...payload, deviceId: props.device.id });
}
</script>

<style scoped>
.device-resources {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.resource-section {
  background: var(--next-bg-main-color, #fff);
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  border-radius: 10px;
  padding: 14px 16px;
}
.section-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
}
.section-head h2 {
  margin: 0;
  font-size: 14px;
  font-weight: 700;
  color: var(--el-text-color-primary, #303133);
}
.section-head span {
  font-size: 11px;
  color: var(--el-text-color-secondary, #909399);
}
.magazine-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(260px, 1fr));
  gap: 10px;
}
.resource-grid,
.disc-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 9px;
}
.section-empty {
  font-size: 12px;
  color: var(--el-text-color-secondary, #909399);
  padding: 8px 0;
}
</style>
