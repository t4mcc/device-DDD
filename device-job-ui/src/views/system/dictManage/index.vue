<template>
  <div class="card table-box">
    <div class="table-header">
      <el-button type="primary" :icon="CirclePlus" @click="handleAdd">新增类型</el-button>
      <el-button :icon="RefreshRight" circle @click="fetchList" />
    </div>
    <el-table v-loading="loading" :data="tableData" border stripe>
      <el-table-column prop="dictName" label="字典名称" min-width="150" />
      <el-table-column prop="dictType" label="字典类型" min-width="180" />
      <el-table-column prop="status" label="状态" width="80" align="center">
        <template #default="{ row }"
          ><el-tag :type="row.status === '0' ? 'success' : 'danger'" size="small">{{
            row.status === "0" ? "正常" : "停用"
          }}</el-tag></template
        >
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="170" align="center" />
      <el-table-column label="操作" width="180" fixed="right" align="center">
        <template #default="{ row }">
          <el-dropdown @command="cmd => handleCommand(cmd, row)">
            <el-button link type="primary" :icon="Operation">操作</el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="edit" :icon="EditPen">编辑</el-dropdown-item>
                <el-dropdown-item command="data" :icon="Grid">字典数据</el-dropdown-item>
                <el-dropdown-item command="delete" :icon="Delete" divided>删除</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination
      v-model:current-page="page.pageNum"
      v-model:page-size="page.pageSize"
      :total="page.total"
      :page-sizes="[10, 20, 50, 100]"
      layout="total,sizes,prev,pager,next,jumper"
      background
      style="margin-top: 16px; justify-content: flex-end"
      @size-change="fetchList"
      @current-change="fetchList"
    />

    <el-dialog
      v-model="dVisible"
      :title="isEdit ? '编辑字典类型' : '新增字典类型'"
      width="500px"
      :close-on-click-modal="false"
      @closed="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="字典名称" prop="dictName"><el-input v-model="form.dictName" maxlength="100" /></el-form-item>
        <el-form-item label="字典类型" prop="dictType"
          ><el-input v-model="form.dictType" maxlength="100" placeholder="小写字母开头,如: sys_normal_disable"
        /></el-form-item>
        <el-form-item v-if="isEdit" label="状态"
          ><el-radio-group v-model="form.status"
            ><el-radio value="0">正常</el-radio><el-radio value="1">停用</el-radio></el-radio-group
          ></el-form-item
        >
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" maxlength="500" /></el-form-item>
      </el-form>
      <template #footer
        ><el-button @click="dVisible = false">取 消</el-button
        ><el-button type="primary" :loading="saving" @click="handleSubmit">确 定</el-button></template
      >
    </el-dialog>

    <el-dialog v-model="dataVisible" :title="`字典数据: ${currentType}`" width="750px" :close-on-click-modal="false">
      <div style="margin-bottom: 12px">
        <el-button type="primary" size="small" :icon="CirclePlus" @click="handleAddData">新增</el-button>
      </div>
      <el-table :data="dataList" border stripe size="small">
        <el-table-column prop="dictLabel" label="字典标签" min-width="120" />
        <el-table-column prop="dictValue" label="字典键值" min-width="120" />
        <el-table-column prop="dictSort" label="排序" width="70" align="center" />
        <el-table-column prop="status" label="状态" width="70" align="center">
          <template #default="{ row }"
            ><el-tag :type="row.status === '0' ? 'success' : 'danger'" size="small">{{
              row.status === "0" ? "正常" : "停用"
            }}</el-tag></template
          >
        </el-table-column>
        <el-table-column label="操作" width="140" align="center">
          <template #default="{ row }">
            <el-button link type="primary" size="small" :icon="EditPen" @click="handleEditData(row)">编辑</el-button>
            <el-button link type="danger" size="small" :icon="Delete" @click="handleDeleteData(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        v-model:current-page="dPage.pageNum"
        v-model:page-size="dPage.pageSize"
        :total="dPage.total"
        :page-sizes="[10, 20, 50]"
        layout="total,sizes,prev,pager,next"
        background
        style="margin-top: 12px; justify-content: flex-end"
        small
        @size-change="fetchDataList"
        @current-change="fetchDataList"
      />
    </el-dialog>

    <el-dialog v-model="d2Visible" :title="dataIsEdit ? '编辑字典数据' : '新增字典数据'" width="500px" append-to-body>
      <el-form ref="d2FormRef" :model="dataForm" :rules="d2Rules" label-width="90px">
        <el-form-item label="字典标签" prop="dictLabel"><el-input v-model="dataForm.dictLabel" maxlength="100" /></el-form-item>
        <el-form-item label="字典键值" prop="dictValue"><el-input v-model="dataForm.dictValue" maxlength="100" /></el-form-item>
        <el-form-item label="显示排序"><el-input-number v-model="dataForm.dictSort" :min="0" :max="9999" /></el-form-item>
        <el-form-item label="回显样式"
          ><el-input v-model="dataForm.listClass" placeholder="如: primary, success, warning"
        /></el-form-item>
        <el-form-item v-if="dataIsEdit" label="状态"
          ><el-radio-group v-model="dataForm.status"
            ><el-radio value="0">正常</el-radio><el-radio value="1">停用</el-radio></el-radio-group
          ></el-form-item
        >
        <el-form-item label="备注"><el-input v-model="dataForm.remark" type="textarea" maxlength="500" /></el-form-item>
      </el-form>
      <template #footer
        ><el-button @click="d2Visible = false">取 消</el-button
        ><el-button type="primary" :loading="d2Saving" @click="handleDataSubmit">确 定</el-button></template
      >
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="dictManage">
import { ref, reactive, onMounted } from "vue";
import { ElMessage, ElMessageBox, FormInstance, FormRules } from "element-plus";
import { CirclePlus, RefreshRight, EditPen, Delete, Operation, Grid } from "@element-plus/icons-vue";
import {
  getDictTypeListApi,
  addDictTypeApi,
  editDictTypeApi,
  deleteDictTypeApi,
  getDictDataListApi,
  addDictDataApi,
  editDictDataApi,
  deleteDictDataApi
} from "@/api/modules/system";
import type { System } from "@/api/interface";

const loading = ref(false);
const tableData = ref<System.Dict.ResType[]>([]);
const page = reactive({ pageNum: 1, pageSize: 10, total: 0 });
const dVisible = ref(false);
const isEdit = ref(false);
const saving = ref(false);
const formRef = ref<FormInstance>();
const form = reactive({ dictId: 0, dictName: "", dictType: "", status: "0", remark: "" });
const rules: FormRules = { dictName: [{ required: true }], dictType: [{ required: true }] };

const dataVisible = ref(false);
const currentType = ref("");
const dataList = ref<System.Dict.ResData[]>([]);
const dPage = reactive({ pageNum: 1, pageSize: 10, total: 0 });
const d2Visible = ref(false);
const dataIsEdit = ref(false);
const d2Saving = ref(false);
const d2FormRef = ref<FormInstance>();
const dataForm = reactive({ dictCode: 0, dictLabel: "", dictValue: "", dictSort: 0, listClass: "", status: "0", remark: "" });
const d2Rules: FormRules = { dictLabel: [{ required: true }], dictValue: [{ required: true }] };

const fetchList = async () => {
  loading.value = true;
  try {
    const r = await getDictTypeListApi({ pageNum: page.pageNum, pageSize: page.pageSize });
    if (r.rows) {
      tableData.value = r.rows;
      page.total = r.total || 0;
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
const handleEdit = (row: System.Dict.ResType) => {
  isEdit.value = true;
  form.dictId = row.dictId;
  form.dictName = row.dictName;
  form.dictType = row.dictType;
  form.status = row.status;
  form.remark = row.remark || "";
  dVisible.value = true;
};
const handleDelete = async (row: System.Dict.ResType) => {
  await ElMessageBox.confirm(`确认删除「${row.dictName}」？`, "删除", { type: "warning" });
  await deleteDictTypeApi(String(row.dictId));
  ElMessage.success("删除成功");
  fetchList();
};
const handleData = (row: System.Dict.ResType) => {
  currentType.value = row.dictType;
  dataVisible.value = true;
  fetchDataList();
};
const handleCommand = (cmd: string, row: System.Dict.ResType) => {
  if (cmd === "edit") handleEdit(row);
  else if (cmd === "data") handleData(row);
  else if (cmd === "delete") handleDelete(row);
};
const handleSubmit = async () => {
  const v = await formRef.value?.validate().catch(() => false);
  if (!v) return;
  saving.value = true;
  try {
    await (isEdit.value ? editDictTypeApi : addDictTypeApi)(form);
    ElMessage.success(isEdit.value ? "修改成功" : "新增成功");
    dVisible.value = false;
    fetchList();
  } catch {
  } finally {
    saving.value = false;
  }
};
const resetForm = () => {
  form.dictId = 0;
  form.dictName = "";
  form.dictType = "";
  form.status = "0";
  form.remark = "";
  formRef.value?.clearValidate();
};

const fetchDataList = async () => {
  try {
    const r = await getDictDataListApi({ dictType: currentType.value, pageNum: dPage.pageNum, pageSize: dPage.pageSize });
    if (r.rows) {
      dataList.value = r.rows;
      dPage.total = r.total || 0;
    }
  } catch {}
};
const handleAddData = () => {
  dataIsEdit.value = false;
  dataForm.dictCode = 0;
  dataForm.dictLabel = "";
  dataForm.dictValue = "";
  dataForm.dictSort = 0;
  dataForm.listClass = "";
  dataForm.status = "0";
  dataForm.remark = "";
  d2FormRef.value?.clearValidate();
  d2Visible.value = true;
};
const handleEditData = (row: System.Dict.ResData) => {
  dataIsEdit.value = true;
  dataForm.dictCode = row.dictCode;
  dataForm.dictLabel = row.dictLabel;
  dataForm.dictValue = row.dictValue;
  dataForm.dictSort = row.dictSort;
  dataForm.listClass = row.listClass || "";
  dataForm.status = row.status;
  dataForm.remark = row.remark || "";
  d2Visible.value = true;
};
const handleDeleteData = async (row: System.Dict.ResData) => {
  await ElMessageBox.confirm(`确认删除「${row.dictLabel}」？`, "删除", { type: "warning" });
  await deleteDictDataApi(String(row.dictCode));
  ElMessage.success("删除成功");
  fetchDataList();
};
const handleDataSubmit = async () => {
  const v = await d2FormRef.value?.validate().catch(() => false);
  if (!v) return;
  d2Saving.value = true;
  try {
    const api = dataIsEdit.value ? editDictDataApi : addDictDataApi;
    await api({ ...dataForm, dictType: currentType.value });
    ElMessage.success(dataIsEdit.value ? "修改成功" : "新增成功");
    d2Visible.value = false;
    fetchDataList();
  } catch {
  } finally {
    d2Saving.value = false;
  }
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
