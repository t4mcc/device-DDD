<template>
  <div class="card table-box">
    <div class="table-header">
      <el-button type="primary" :icon="CirclePlus" @click="handleAdd">新增</el-button>
      <el-button :icon="RefreshRight" circle @click="fetchList" />
    </div>
    <el-table v-loading="loading" :data="tableData" border stripe>
      <el-table-column prop="noticeTitle" label="公告标题" min-width="200" show-overflow-tooltip />
      <el-table-column prop="noticeType" label="类型" width="80" align="center">
        <template #default="{ row }"
          ><el-tag :type="row.noticeType === '1' ? 'warning' : 'info'" size="small">{{
            row.noticeType === "1" ? "通知" : "公告"
          }}</el-tag></template
        >
      </el-table-column>
      <el-table-column prop="status" label="状态" width="80" align="center">
        <template #default="{ row }"
          ><el-tag :type="row.status === '0' ? 'success' : 'danger'" size="small">{{
            row.status === "0" ? "正常" : "关闭"
          }}</el-tag></template
        >
      </el-table-column>
      <el-table-column prop="createBy" label="创建者" width="100" align="center" />
      <el-table-column prop="createTime" label="创建时间" width="170" align="center" />
      <el-table-column label="操作" width="150" fixed="right" align="center">
        <template #default="{ row }">
          <el-dropdown @command="cmd => handleCommand(cmd, row)">
            <el-button link type="primary" :icon="Operation">操作</el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="edit" :icon="EditPen">编辑</el-dropdown-item>
                <el-dropdown-item command="detail" :icon="View">详情</el-dropdown-item>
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
      :title="isEdit ? '编辑公告' : '新增公告'"
      width="650px"
      :close-on-click-modal="false"
      @closed="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="公告标题" prop="noticeTitle"><el-input v-model="form.noticeTitle" maxlength="50" /></el-form-item>
        <el-form-item label="类型"
          ><el-radio-group v-model="form.noticeType"
            ><el-radio value="1">通知</el-radio><el-radio value="2">公告</el-radio></el-radio-group
          ></el-form-item
        >
        <el-form-item label="内容"
          ><el-input v-model="form.noticeContent" type="textarea" :rows="4" maxlength="2000"
        /></el-form-item>
        <el-form-item v-if="isEdit" label="状态"
          ><el-radio-group v-model="form.status"
            ><el-radio value="0">正常</el-radio><el-radio value="1">关闭</el-radio></el-radio-group
          ></el-form-item
        >
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" maxlength="500" /></el-form-item>
      </el-form>
      <template #footer
        ><el-button @click="dVisible = false">取 消</el-button
        ><el-button type="primary" :loading="saving" @click="handleSubmit">确 定</el-button></template
      >
    </el-dialog>

    <el-dialog v-model="detailVisible" title="公告详情" width="600px">
      <el-descriptions v-if="detail" :column="1" border>
        <el-descriptions-item label="标题">{{ detail.noticeTitle }}</el-descriptions-item>
        <el-descriptions-item label="类型">{{ detail.noticeType === "1" ? "通知" : "公告" }}</el-descriptions-item>
        <el-descriptions-item label="内容">{{ detail.noticeContent }}</el-descriptions-item>
        <el-descriptions-item label="创建者">{{ detail.createBy }}</el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ detail.createTime }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="noticeManage">
import { ref, reactive, onMounted } from "vue";
import { ElMessage, ElMessageBox, FormInstance, FormRules } from "element-plus";
import { CirclePlus, RefreshRight, EditPen, Delete, Operation, View } from "@element-plus/icons-vue";
import { getNoticeListApi, addNoticeApi, editNoticeApi, deleteNoticeApi } from "@/api/modules/system";
import type { System } from "@/api/interface";

const loading = ref(false);
const tableData = ref<System.Notice.ResNotice[]>([]);
const pageable = reactive({ pageNum: 1, pageSize: 10, total: 0 });
const dVisible = ref(false);
const isEdit = ref(false);
const saving = ref(false);
const formRef = ref<FormInstance>();
const form = reactive({ noticeId: 0, noticeTitle: "", noticeType: "1", noticeContent: "", status: "0", remark: "" });
const rules: FormRules = { noticeTitle: [{ required: true }] };
const detailVisible = ref(false);
const detail = ref<System.Notice.ResNotice | null>(null);

const fetchList = async () => {
  loading.value = true;
  try {
    const r = await getNoticeListApi({ pageNum: pageable.pageNum, pageSize: pageable.pageSize });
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
const handleEdit = (row: System.Notice.ResNotice) => {
  isEdit.value = true;
  form.noticeId = row.noticeId;
  form.noticeTitle = row.noticeTitle;
  form.noticeType = row.noticeType;
  form.noticeContent = row.noticeContent || "";
  form.status = row.status;
  form.remark = row.remark || "";
  dVisible.value = true;
};
const handleDetail = (row: System.Notice.ResNotice) => {
  detail.value = row;
  detailVisible.value = true;
};
const handleDelete = async (row: System.Notice.ResNotice) => {
  await ElMessageBox.confirm(`确认删除「${row.noticeTitle}」？`, "删除", { type: "warning" });
  await deleteNoticeApi(String(row.noticeId));
  ElMessage.success("删除成功");
  fetchList();
};
const handleCommand = (cmd: string, row: System.Notice.ResNotice) => {
  if (cmd === "edit") handleEdit(row);
  else if (cmd === "detail") handleDetail(row);
  else if (cmd === "delete") handleDelete(row);
};
const handleSubmit = async () => {
  const v = await formRef.value?.validate().catch(() => false);
  if (!v) return;
  saving.value = true;
  try {
    await (isEdit.value ? editNoticeApi : addNoticeApi)(form);
    ElMessage.success(isEdit.value ? "修改成功" : "新增成功");
    dVisible.value = false;
    fetchList();
  } catch {
  } finally {
    saving.value = false;
  }
};
const resetForm = () => {
  form.noticeId = 0;
  form.noticeTitle = "";
  form.noticeType = "1";
  form.noticeContent = "";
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
