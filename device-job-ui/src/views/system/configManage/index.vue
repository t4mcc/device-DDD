<template>
  <div class="card table-box">
    <div class="table-header">
      <el-button type="primary" :icon="CirclePlus" @click="handleAdd">新增</el-button>
      <el-button :icon="RefreshRight" circle @click="fetchList" />
    </div>
    <el-table v-loading="loading" :data="tableData" border stripe>
      <el-table-column prop="configName" label="参数名称" min-width="160" />
      <el-table-column prop="configKey" label="参数键名" min-width="180" show-overflow-tooltip />
      <el-table-column prop="configValue" label="参数键值" min-width="200" show-overflow-tooltip />
      <el-table-column prop="configType" label="系统内置" width="90" align="center">
        <template #default="{ row }"
          ><el-tag :type="row.configType === 'Y' ? 'warning' : 'info'" size="small">{{
            row.configType === "Y" ? "是" : "否"
          }}</el-tag></template
        >
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="170" align="center" />
      <el-table-column label="操作" width="120" fixed="right" align="center">
        <template #default="{ row }">
          <el-dropdown @command="cmd => handleCommand(cmd, row)">
            <el-button link type="primary" :icon="Operation">操作</el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="edit" :icon="EditPen">编辑</el-dropdown-item>
                <el-dropdown-item command="delete" :icon="Delete" divided>删除</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination
      v-model:current-page="pageable.pageNum"
      v-model:page-size="pageable.pageSize"
      :total="pageable.total"
      :page-sizes="[10, 20, 50, 100]"
      layout="total,sizes,prev,pager,next,jumper"
      background
      style="margin-top: 16px; justify-content: flex-end"
      @size-change="fetchList"
      @current-change="fetchList"
    />

    <el-dialog
      v-model="dVisible"
      :title="isEdit ? '编辑参数' : '新增参数'"
      width="550px"
      :close-on-click-modal="false"
      @closed="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="参数名称" prop="configName"><el-input v-model="form.configName" maxlength="100" /></el-form-item>
        <el-form-item label="参数键名" prop="configKey"><el-input v-model="form.configKey" maxlength="100" /></el-form-item>
        <el-form-item label="参数键值" prop="configValue"
          ><el-input v-model="form.configValue" type="textarea" :rows="3" maxlength="500"
        /></el-form-item>
        <el-form-item v-if="isEdit" label="系统内置">
          <el-radio-group v-model="form.configType"
            ><el-radio value="Y">是</el-radio><el-radio value="N">否</el-radio></el-radio-group
          >
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" maxlength="500" /></el-form-item>
      </el-form>
      <template #footer
        ><el-button @click="dVisible = false">取 消</el-button
        ><el-button type="primary" :loading="saving" @click="handleSubmit">确 定</el-button></template
      >
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="configManage">
import { ref, reactive, onMounted } from "vue";
import { ElMessage, ElMessageBox, FormInstance, FormRules } from "element-plus";
import { CirclePlus, RefreshRight, EditPen, Delete, Operation } from "@element-plus/icons-vue";
import { getConfigListApi, addConfigApi, editConfigApi, deleteConfigApi } from "@/api/modules/system";
import type { System } from "@/api/interface";

const loading = ref(false);
const tableData = ref<System.Config.ResConfig[]>([]);
const pageable = reactive({ pageNum: 1, pageSize: 10, total: 0 });
const dVisible = ref(false);
const isEdit = ref(false);
const saving = ref(false);
const formRef = ref<FormInstance>();
const form = reactive({ configId: 0, configName: "", configKey: "", configValue: "", configType: "Y", remark: "" });
const rules: FormRules = { configName: [{ required: true }], configKey: [{ required: true }], configValue: [{ required: true }] };

const fetchList = async () => {
  loading.value = true;
  try {
    const r = await getConfigListApi({ pageNum: pageable.pageNum, pageSize: pageable.pageSize });
    if (r.rows) {
      tableData.value = r.rows;
      pageable.total = r.total || 0;
    }
  } catch {
  } finally {
    loading.value = false;
  }
};
const handleAdd = () => {
  isEdit.value = false;
  resetForm();
  dVisible.value = true;
};
const handleEdit = (row: System.Config.ResConfig) => {
  isEdit.value = true;
  form.configId = row.configId;
  form.configName = row.configName;
  form.configKey = row.configKey;
  form.configValue = row.configValue;
  form.configType = row.configType;
  form.remark = row.remark || "";
  dVisible.value = true;
};
const handleDelete = async (row: System.Config.ResConfig) => {
  await ElMessageBox.confirm(`确认删除「${row.configName}」？`, "删除", { type: "warning" });
  await deleteConfigApi(String(row.configId));
  ElMessage.success("删除成功");
  fetchList();
};
const handleCommand = (cmd: string, row: System.Config.ResConfig) => {
  if (cmd === "edit") handleEdit(row);
  else if (cmd === "delete") handleDelete(row);
};
const handleSubmit = async () => {
  const v = await formRef.value?.validate().catch(() => false);
  if (!v) return;
  saving.value = true;
  try {
    await (isEdit.value ? editConfigApi : addConfigApi)(form);
    ElMessage.success(isEdit.value ? "修改成功" : "新增成功");
    dVisible.value = false;
    fetchList();
  } catch {
  } finally {
    saving.value = false;
  }
};
const resetForm = () => {
  form.configId = 0;
  form.configName = "";
  form.configKey = "";
  form.configValue = "";
  form.configType = "Y";
  form.remark = "";
  formRef.value?.clearValidate();
};
onMounted(() => fetchList());
</script>
<style scoped lang="scss">
.table-box {
  padding: 20px;
}
.table-header {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
}
</style>
