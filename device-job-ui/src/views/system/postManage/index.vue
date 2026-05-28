<template>
  <div class="card table-box">
    <div class="table-header">
      <el-button type="primary" :icon="CirclePlus" @click="handleAdd">新增</el-button>
      <el-button :icon="RefreshRight" circle @click="fetchList" />
    </div>
    <el-table v-loading="loading" :data="tableData" border stripe>
      <el-table-column prop="postCode" label="岗位编码" min-width="130" />
      <el-table-column prop="postName" label="岗位名称" min-width="140" />
      <el-table-column prop="postSort" label="排序" width="80" align="center" />
      <el-table-column label="状态" width="80" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === '0' ? 'success' : 'danger'" size="small">{{
            row.status === "0" ? "正常" : "停用"
          }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="170" align="center" />
      <el-table-column label="操作" width="120" fixed="right" align="center">
        <template #default="{ row }">
          <el-dropdown @command="(cmd: string) => handleCommand(cmd, row)">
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
      layout="total, sizes, prev, pager, next, jumper"
      background
      style="margin-top: 16px; justify-content: flex-end"
      @size-change="fetchList"
      @current-change="fetchList"
    />
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑岗位' : '新增岗位'"
      width="500px"
      :close-on-click-modal="false"
      @closed="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="岗位名称" prop="postName"><el-input v-model="form.postName" maxlength="50" /></el-form-item>
        <el-form-item label="岗位编码" prop="postCode"><el-input v-model="form.postCode" maxlength="64" /></el-form-item>
        <el-form-item label="显示排序" prop="postSort"
          ><el-input-number v-model="form.postSort" :min="0" :max="9999"
        /></el-form-item>
        <el-form-item v-if="isEdit" label="状态">
          <el-radio-group v-model="form.status">
            <el-radio value="0">正常</el-radio>
            <el-radio value="1">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" maxlength="500" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="postManage">
import { ref, reactive, onMounted } from "vue";
import { ElMessage, ElMessageBox, FormInstance, FormRules } from "element-plus";
import { CirclePlus, RefreshRight, EditPen, Delete, Operation } from "@element-plus/icons-vue";
import { getPostListApi, addPostApi, editPostApi, deletePostApi } from "@/api/modules/system";
import type { System } from "@/api/interface";

const loading = ref(false);
const tableData = ref<System.Post.ResPost[]>([]);
const pageable = reactive({ pageNum: 1, pageSize: 10, total: 0 });
const dialogVisible = ref(false);
const isEdit = ref(false);
const saving = ref(false);
const formRef = ref<FormInstance>();
const form = reactive({ postId: 0, postName: "", postCode: "", postSort: "0", status: "0", remark: "" });
const rules: FormRules = {
  postName: [{ required: true, message: "请输入岗位名称" }],
  postCode: [{ required: true, message: "请输入岗位编码" }],
  postSort: [{ required: true, message: "请输入排序" }]
};

const fetchList = async () => {
  loading.value = true;
  try {
    const r = await getPostListApi({ pageNum: pageable.pageNum, pageSize: pageable.pageSize });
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
  dialogVisible.value = true;
};
const handleEdit = (row: System.Post.ResPost) => {
  isEdit.value = true;
  form.postId = row.postId;
  form.postName = row.postName;
  form.postCode = row.postCode;
  form.postSort = row.postSort;
  form.status = row.status;
  form.remark = row.remark || "";
  dialogVisible.value = true;
};
const handleDelete = async (row: System.Post.ResPost) => {
  await ElMessageBox.confirm(`确认删除「${row.postName}」？`, "删除", { type: "warning" });
  await deletePostApi(String(row.postId));
  ElMessage.success("删除成功");
  fetchList();
};
const handleCommand = (cmd: string, row: System.Post.ResPost) => {
  if (cmd === "edit") handleEdit(row);
  else if (cmd === "delete") handleDelete(row);
};
const handleSubmit = async () => {
  const v = await formRef.value?.validate().catch(() => false);
  if (!v) return;
  saving.value = true;
  try {
    await (isEdit.value ? editPostApi : addPostApi)(form);
    ElMessage.success(isEdit.value ? "修改成功" : "新增成功");
    dialogVisible.value = false;
    fetchList();
  } catch {
  } finally {
    saving.value = false;
  }
};
const resetForm = () => {
  form.postId = 0;
  form.postName = "";
  form.postCode = "";
  form.postSort = "0";
  form.status = "0";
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
