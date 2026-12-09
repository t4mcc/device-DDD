<template>
  <div class="device-resources">
    <ResourceSection v-model="open.magazines" title="盘匣" :count="`共 ${device.magazineCount} 个`" :summary="magazineSummary">
      <MagazineExplorer :columns="device.columns" :device-id="device.id" @open="$emit('openMagazine', $event)" />
      <div v-if="!device.magazines.length" class="section-empty">暂无盘匣</div>
    </ResourceSection>

    <ResourceSection v-model="open.drives" :count="`${device.drives.length} 个`" :summary="driveSummary" title="光驱">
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
    </ResourceSection>

    <ResourceSection
      v-model="open.robot"
      :count="device.robot ? '1 个' : '0 个'"
      :summary="device.robot?.status || '暂无机械手'"
      title="机械手"
    >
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
    </ResourceSection>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, watch } from "vue";
import DriveCard from "./DriveCard.vue";
import MagazineExplorer from "./MagazineExplorer.vue";
import ResourceSection from "./ResourceSection.vue";
import RobotCard from "./RobotCard.vue";
import type { DevicePageModel, MagazineView, ResourceKind, ResourceSelection } from "../types";

const props = defineProps<{
  device: DevicePageModel;
  selection?: ResourceSelection | null;
}>();

defineEmits<{
  select: [ResourceSelection];
  openMagazine: [MagazineView];
}>();

const open = reactive({ magazines: true, drives: false, robot: false });

const magazineSummary = computed(() => {
  const total = props.device.magazines.reduce((sum, magazine) => sum + magazine.total, 0);
  const occupied = props.device.magazines.reduce((sum, magazine) => sum + magazine.occupied, 0);
  return `${occupied} / ${total} 槽位已占用 · 点击盘匣查看槽位`;
});

const driveSummary = computed(() => {
  const busy = props.device.drives.filter(drive => drive.status === "BUSY").length;
  if (!props.device.drives.length) {
    return "暂无光驱";
  }
  return busy > 0 ? `${busy} 个忙碌` : "全部空闲";
});

watch(
  () => props.device.id,
  () => {
    open.magazines = true;
    open.drives = false;
    open.robot = false;
  }
);

function isSelected(kind: ResourceKind, id: number) {
  return props.selection?.kind === kind && props.selection?.id === id;
}
</script>

<style scoped>
.device-resources {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.resource-grid {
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
