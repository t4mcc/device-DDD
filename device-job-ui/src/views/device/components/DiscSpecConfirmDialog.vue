<template>
  <el-dialog v-model="visible" title="规格确认" width="440px" append-to-body>
    <div class="spec-body">
      <p class="spec-hint">将为 {{ discCount }} 张光盘确认型号与介质状态</p>

      <label class="spec-field">
        <span>型号</span>
        <el-select v-model="form.model" placeholder="选择光盘型号" :loading="loading">
          <el-option
            v-for="item in models"
            :key="item.model"
            :label="`${item.model} · ${item.sideCount} 面`"
            :value="item.model"
          />
        </el-select>
      </label>

      <label class="spec-field">
        <span>盘面</span>
        <el-select v-model="form.side">
          <el-option v-for="side in sideOptions" :key="side" :label="`${side} 面`" :value="side" />
        </el-select>
      </label>

      <label class="spec-field">
        <span>介质状态</span>
        <el-select v-model="form.status">
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </label>

      <div v-if="errorMessage" class="spec-error">{{ errorMessage }}</div>
    </div>

    <template #footer>
      <el-button @click="close">取消</el-button>
      <el-button type="primary" :disabled="loading || !form.model" @click="submit">确认</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, reactive, ref, watch } from "vue";
import { ElMessage } from "element-plus";
import { queryDiscModelsApi } from "@/api/modules/deviceControl";
import type { DiscModelVO } from "@/api/interface/deviceControl";

const props = defineProps<{
  visible: boolean;
  discCount: number;
}>();

const emit = defineEmits<{
  "update:visible": [boolean];
  confirm: [{ model: string; side: string; status: string }];
}>();

const visible = computed({
  get: () => props.visible,
  set: (value: boolean) => emit("update:visible", value)
});

const models = ref<DiscModelVO[]>([]);
const loading = ref(false);
const errorMessage = ref("");
const form = reactive({ model: "", side: "A", status: "UNUSED" });

const statusOptions = [
  { value: "UNUSED", label: "未使用" },
  { value: "FULL", label: "已写满" },
  { value: "CLOSED", label: "已封盘" },
  { value: "ABNORMAL", label: "异常" }
];

const selectedModel = computed(() => models.value.find(item => item.model === form.model) ?? null);
const sideOptions = computed(() => (selectedModel.value && selectedModel.value.sideCount <= 1 ? ["A"] : ["A", "B"]));

watch(
  () => props.visible,
  async open => {
    if (!open) {
      return;
    }
    errorMessage.value = "";
    form.status = "UNUSED";
    if (!models.value.length) {
      loading.value = true;
      try {
        models.value = (await queryDiscModelsApi()) || [];
      } catch (error: any) {
        errorMessage.value = error?.msg || error?.message || "型号目录加载失败";
      } finally {
        loading.value = false;
      }
    }
    if (!form.model && models.value.length) {
      form.model = models.value[0].model;
    }
    if (!sideOptions.value.includes(form.side)) {
      form.side = "A";
    }
  }
);

function close() {
  emit("update:visible", false);
}

function submit() {
  if (!form.model) {
    ElMessage.warning("请选择光盘型号");
    return;
  }
  emit("confirm", { model: form.model, side: form.side, status: form.status });
}
</script>

<style scoped>
.spec-body {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.spec-hint {
  margin: 0;
  color: var(--el-text-color-secondary, #909399);
  font-size: 12px;
}
.spec-field {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 12px;
  color: var(--el-text-color-secondary, #909399);
}
.spec-error {
  color: var(--el-color-danger, #f56c6c);
  font-size: 12px;
}
</style>
