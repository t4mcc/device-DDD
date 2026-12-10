<template>
  <div class="device-page" v-loading="loading || detailLoading">
    <DeviceHeader :loading="loading || detailLoading" @refresh="refresh" @sync="syncCurrent" @add="addVisible = true" />

    <DeviceTabs :model-value="activeId" :devices="tabs" @update:model-value="handleDeviceChange" />

    <template v-if="device">
      <DeviceOverview :device="device" @toggle-activation="toggleActivation" @delete-device="deleteCurrent" />
      <DeviceStats v-if="stats" :stats="stats" />
      <DeviceResources :device="device" :selection="selected" @select="handleSelect" @open-magazine="openMagazineDialog" />
    </template>

    <el-empty v-else-if="!loading && !tabs.length" description="暂无设备，请先添加设备" />
    <el-empty v-else-if="!loading" description="请选择设备" />

    <ResourceDrawer
      v-if="device"
      v-model:visible="drawerVisible"
      :device="device"
      :selection="selected"
      @refresh="reloadCurrent"
    />

    <MagazineSlotsDialog
      v-if="device"
      v-model:visible="magazineDialogVisible"
      :activated="device.activated"
      :device-id="device.id"
      :device-name="device.name"
      :drives="device.drives"
      :magazine="selectedMagazine"
      @refresh="reloadCurrent"
    />

    <AddDeviceDialog v-model:visible="addVisible" @saved="handleDeviceSaved" />
  </div>
</template>

<script setup lang="ts" name="DevicePage">
import { computed, onMounted, ref } from "vue";
import { ElMessageBox } from "element-plus";
import { activateDeviceApi, deleteDeviceApi, queryDeviceDetailApi, queryDevicesApi } from "@/api/modules/deviceControl";
import type { DeviceDetailVO } from "@/api/interface/deviceControl";
import AddDeviceDialog from "./components/AddDeviceDialog.vue";
import DeviceHeader from "./components/DeviceHeader.vue";
import DeviceOverview from "./components/DeviceOverview.vue";
import DeviceResources from "./components/DeviceResources.vue";
import DeviceStats from "./components/DeviceStats.vue";
import DeviceTabs from "./components/DeviceTabs.vue";
import MagazineSlotsDialog from "./components/MagazineSlotsDialog.vue";
import ResourceDrawer from "./components/ResourceDrawer.vue";
import { toDevicePage, toDeviceTab, toStats } from "./mapper";
import type { DevicePageModel, DeviceTab, MagazineView, ResourceSelection } from "./types";

const tabs = ref<DeviceTab[]>([]);
const activeId = ref(0);
const details = ref<Record<number, DevicePageModel>>({});
const loading = ref(false);
const detailLoading = ref(false);
const selected = ref<ResourceSelection | null>(null);
const drawerVisible = ref(false);
const magazineDialogVisible = ref(false);
const selectedMagazineId = ref<number | null>(null);
const addVisible = ref(false);

const device = computed(() => details.value[activeId.value] ?? null);
const stats = computed(() => (device.value ? toStats(device.value) : null));
const selectedMagazine = computed<MagazineView | null>(
  () => device.value?.magazines.find(magazine => magazine.id === selectedMagazineId.value) ?? null
);

async function loadDevices() {
  loading.value = true;
  try {
    const list = (await queryDevicesApi()) || [];
    tabs.value = list.map(toDeviceTab);
    if (!tabs.value.some(tab => tab.id === activeId.value)) {
      activeId.value = tabs.value[0]?.id ?? 0;
    }
    if (activeId.value) {
      await loadDetail(activeId.value);
    }
  } catch {
    tabs.value = [];
  } finally {
    loading.value = false;
  }
}

async function loadDetail(deviceId: number, force = false) {
  if (!deviceId) return;
  if (!force && details.value[deviceId]) return;
  detailLoading.value = true;
  try {
    const summary = tabs.value.find(tab => tab.id === deviceId);
    const detail = (await queryDeviceDetailApi(deviceId)) as DeviceDetailVO;
    details.value = {
      ...details.value,
      [deviceId]: toDevicePage(summary, detail)
    };
  } finally {
    detailLoading.value = false;
  }
}

function handleDeviceChange(deviceId: number) {
  activeId.value = deviceId;
  selected.value = null;
  drawerVisible.value = false;
  void loadDetail(deviceId);
}

function handleSelect(selection: ResourceSelection) {
  selected.value = selection;
  drawerVisible.value = true;
}

function openMagazineDialog(magazine: MagazineView) {
  selectedMagazineId.value = magazine.id;
  magazineDialogVisible.value = true;
}

async function reloadCurrent() {
  if (!activeId.value) return;
  await loadDetail(activeId.value, true);
}

async function refresh() {
  details.value = {};
  await loadDevices();
}

async function syncCurrent() {
  await reloadCurrent();
}

async function toggleActivation() {
  if (!device.value) return;
  try {
    await activateDeviceApi({
      deviceId: device.value.id,
      activated: !device.value.activated
    });
    await reloadCurrent();
  } catch {
    // 错误已由请求层提示
  }
}

async function deleteCurrent() {
  if (!device.value) return;
  try {
    await ElMessageBox.confirm(`确认删除设备「${device.value.name}」？`, "删除设备", {
      confirmButtonText: "删除",
      cancelButtonText: "取消",
      type: "warning"
    });
  } catch {
    return;
  }
  try {
    await deleteDeviceApi(device.value.id);
    details.value = {};
    await loadDevices();
  } catch {
    // 错误已由请求层提示
  }
}

async function handleDeviceSaved(deviceId: number) {
  details.value = {};
  await loadDevices();
  if (deviceId) {
    activeId.value = deviceId;
    await loadDetail(deviceId, true);
  }
}

onMounted(() => {
  void loadDevices();
});
</script>

<style scoped>
.device-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-height: 100%;
  padding: 20px 22px 28px;
  background: var(--next-bg-main-color, #f5f7fa);
}
</style>
