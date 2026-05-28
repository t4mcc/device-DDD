<template>
  <div class="card table-box">
    <div class="table-header">
      <div class="header-button-lf">
        <el-button type="primary" :icon="CirclePlus" @click="handleAdd">新增用户</el-button>
        <el-button :icon="RefreshRight" circle @click="fetchList" />
      </div>
      <div class="header-button-ri">
        <el-input v-model="query.loginName" placeholder="登录账号" clearable style="width: 180px" @keyup.enter="search" />
        <el-button :icon="Search" @click="search" />
      </div>
    </div>

    <el-table v-loading="loading" :data="tableData" border stripe>
      <el-table-column prop="userId" label="ID" width="70" align="center" />
      <el-table-column prop="loginName" label="登录账号" min-width="120" show-overflow-tooltip />
      <el-table-column prop="userName" label="用户名称" min-width="120" show-overflow-tooltip />
      <el-table-column prop="email" label="邮箱" min-width="160" show-overflow-tooltip />
      <el-table-column prop="phonenumber" label="手机号" width="130" align="center" />
      <el-table-column prop="sex" label="性别" width="70" align="center">
        <template #default="{ row }">{{ { "0": "男", "1": "女", "2": "未知" }[row.sex] || "-" }}</template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="70" align="center">
        <template #default="{ row }">
          <el-switch v-model="row.status" active-value="0" inactive-value="1" @change="handleStatus(row)" />
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="170" align="center" />
      <el-table-column label="操作" width="120" fixed="right" align="center">
        <template #default="{ row }">
          <el-dropdown @command="cmd => handleCommand(cmd, row)">
            <el-button link type="primary" :icon="Operation">操作</el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="edit" :icon="EditPen">编辑</el-dropdown-item>
                <el-dropdown-item command="resetPwd" :icon="Lock">重置密码</el-dropdown-item>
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

    <!-- 新增/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="550px" :close-on-click-modal="false" @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="90px">
        <el-form-item label="登录账号" prop="loginName">
          <el-input v-model="form.loginName" placeholder="请输入登录账号" maxlength="30" />
        </el-form-item>
        <el-form-item label="用户名称" prop="userName">
          <el-input v-model="form.userName" placeholder="请输入用户名称" maxlength="30" />
        </el-form-item>
        <el-form-item v-if="!isEdit" label="密码" prop="password">
          <el-input v-model="form.password" type="password" placeholder="请输入密码" maxlength="20" show-password />
        </el-form-item>
        <el-form-item label="手机号码">
          <el-input v-model="form.phonenumber" placeholder="请输入手机号码" maxlength="11" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="form.email" placeholder="请输入邮箱" maxlength="50" />
        </el-form-item>
        <el-form-item label="性别">
          <el-select v-model="form.sex" placeholder="请选择" style="width: 100%">
            <el-option label="男" value="0" />
            <el-option label="女" value="1" />
            <el-option label="未知" value="2" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="isEdit" label="状态">
          <el-radio-group v-model="form.status">
            <el-radio value="0">正常</el-radio>
            <el-radio value="1">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" placeholder="请输入备注" maxlength="500" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取 消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">确 定</el-button>
      </template>
    </el-dialog>

    <!-- 重置密码弹窗 -->
    <el-dialog v-model="pwdDialogVisible" title="重置密码" width="400px">
      <el-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" label-width="80px">
        <el-form-item label="新密码" prop="password">
          <el-input v-model="pwdForm.password" type="password" placeholder="请输入新密码" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdDialogVisible = false">取 消</el-button>
        <el-button type="primary" :loading="pwdLoading" @click="handlePwdSubmit">确 定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="accountManage">
import { ref, reactive, onMounted } from "vue";
import { ElMessage, ElMessageBox, FormInstance, FormRules } from "element-plus";
import { Delete, EditPen, CirclePlus, RefreshRight, Search, Lock, Operation } from "@element-plus/icons-vue";
import {
  getUserListApi,
  addUserApi,
  editUserApi,
  deleteUserApi,
  resetUserPwdApi,
  changeUserStatusApi
} from "@/api/modules/system";
import type { System } from "@/api/interface";

const loading = ref(false);
const tableData = ref<System.User.ResUser[]>([]);
const pageable = reactive({ pageNum: 1, pageSize: 10, total: 0 });
const query = reactive({ loginName: "" });

const dialogVisible = ref(false);
const dialogTitle = ref("新增用户");
const submitLoading = ref(false);
const formRef = ref<FormInstance>();
const isEdit = ref(false);

const form = reactive<System.User.Form>({
  loginName: "",
  userName: "",
  password: "",
  sex: "0",
  status: "0",
  email: "",
  phonenumber: "",
  remark: ""
});

const formRules: FormRules = {
  loginName: [{ required: true, message: "请输入登录账号", trigger: "blur" }],
  userName: [{ required: true, message: "请输入用户名称", trigger: "blur" }],
  password: [{ required: true, message: "请输入密码", trigger: "blur", min: 5, max: 20 }]
};

const pwdDialogVisible = ref(false);
const pwdFormRef = ref<FormInstance>();
const pwdLoading = ref(false);
const pwdForm = reactive({ userId: 0, loginName: "", password: "" });
const pwdRules: FormRules = {
  password: [{ required: true, message: "请输入新密码", trigger: "blur", min: 5, max: 20 }]
};

const fetchList = async () => {
  loading.value = true;
  try {
    const res = await getUserListApi({ ...query, pageNum: pageable.pageNum, pageSize: pageable.pageSize });
    if (res.rows) {
      tableData.value = res.rows;
      pageable.total = res.total || 0;
    }
  } catch {
    // interceptor handles
  } finally {
    loading.value = false;
  }
};

const search = () => {
  pageable.pageNum = 1;
  fetchList();
};

const handleAdd = () => {
  isEdit.value = false;
  dialogTitle.value = "新增用户";
  resetForm();
  dialogVisible.value = true;
};

const handleEdit = (row: System.User.ResUser) => {
  isEdit.value = true;
  dialogTitle.value = `编辑用户: ${row.loginName}`;
  form.userId = row.userId;
  form.loginName = row.loginName;
  form.userName = row.userName;
  form.email = row.email || "";
  form.phonenumber = row.phonenumber || "";
  form.sex = row.sex || "0";
  form.status = row.status;
  form.remark = row.remark || "";
  form.password = "";
  dialogVisible.value = true;
};

const handleDelete = async (row: System.User.ResUser) => {
  await ElMessageBox.confirm(`确认删除用户「${row.loginName}」吗？`, "删除确认", { type: "warning" });
  await deleteUserApi(String(row.userId));
  ElMessage.success("删除成功");
  fetchList();
};

const handleStatus = async (row: System.User.ResUser) => {
  try {
    await changeUserStatusApi({ userId: row.userId, status: row.status });
    ElMessage.success("状态修改成功");
  } catch {
    row.status = row.status === "0" ? "1" : "0";
  }
};

/** 操作下拉菜单命令分发 */
const handleCommand = (cmd: string, row: System.User.ResUser) => {
  if (cmd === "edit") handleEdit(row);
  else if (cmd === "resetPwd") handleResetPwd(row);
  else if (cmd === "delete") handleDelete(row);
};

const handleResetPwd = (row: System.User.ResUser) => {
  pwdForm.userId = row.userId;
  pwdForm.loginName = row.loginName;
  pwdForm.password = "";
  pwdDialogVisible.value = true;
};

const handlePwdSubmit = async () => {
  const valid = await pwdFormRef.value?.validate().catch(() => false);
  if (!valid) return;
  pwdLoading.value = true;
  try {
    await resetUserPwdApi(pwdForm);
    ElMessage.success("密码重置成功");
    pwdDialogVisible.value = false;
  } catch {
    // handled
  } finally {
    pwdLoading.value = false;
  }
};

const handleSubmit = async () => {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;
  submitLoading.value = true;
  try {
    const api = isEdit.value ? editUserApi : addUserApi;
    await api(form);
    ElMessage.success(isEdit.value ? "修改成功" : "新增成功");
    dialogVisible.value = false;
    fetchList();
  } catch {
    // handled
  } finally {
    submitLoading.value = false;
  }
};

const resetForm = () => {
  form.userId = undefined;
  form.loginName = "";
  form.userName = "";
  form.password = "";
  form.email = "";
  form.phonenumber = "";
  form.sex = "0";
  form.status = "0";
  form.remark = "";
  formRef.value?.clearValidate();
};

onMounted(() => {
  fetchList();
});
</script>

<style scoped lang="scss">
.table-box {
  padding: 20px;
}
.table-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
  .header-button-lf {
    display: flex;
    gap: 8px;
  }
  .header-button-ri {
    display: flex;
    gap: 8px;
  }
}
</style>
