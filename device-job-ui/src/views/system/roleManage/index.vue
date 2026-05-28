<template>
  <div class="card table-box">
    <div class="table-header">
      <div class="header-button-lf">
        <el-button type="primary" :icon="CirclePlus" @click="handleAdd">新增角色</el-button>
        <el-button :icon="RefreshRight" circle @click="fetchRoleList" />
      </div>
    </div>

    <el-table v-loading="loading" :data="tableData" border stripe>
      <el-table-column prop="roleId" label="角色ID" width="80" align="center" />
      <el-table-column prop="roleName" label="角色名称" min-width="140" show-overflow-tooltip />
      <el-table-column prop="roleKey" label="权限字符" min-width="160" show-overflow-tooltip />
      <el-table-column prop="roleSort" label="显示顺序" width="80" align="center" />
      <el-table-column prop="status" label="状态" width="80" align="center">
        <template #default="{ row }">
          <el-switch v-model="row.status" active-value="0" inactive-value="1" @change="handleStatusChange(row)" />
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="170" align="center" />
      <el-table-column label="操作" width="280" fixed="right" align="center">
        <template #default="{ row }">
          <el-button link type="primary" :icon="EditPen" @click="handleEdit(row)">编辑</el-button>
          <el-button link type="success" :icon="Operation" @click="handleAssignMenu(row)">菜单权限</el-button>
          <el-button link type="danger" :icon="Delete" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <el-pagination
      v-model:current-page="pageable.pageNum"
      v-model:page-size="pageable.pageSize"
      :total="pageable.total"
      :page-sizes="[10, 20, 50, 100]"
      layout="total, sizes, prev, pager, next, jumper"
      background
      style="margin-top: 16px; justify-content: flex-end"
      @size-change="fetchRoleList"
      @current-change="fetchRoleList"
    />

    <!-- 新增/编辑 对话框 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="550px" :close-on-click-modal="false" @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="100px">
        <el-form-item label="角色名称" prop="roleName">
          <el-input v-model="form.roleName" placeholder="请输入角色名称" maxlength="30" />
        </el-form-item>
        <el-form-item label="权限字符" prop="roleKey">
          <el-input v-model="form.roleKey" placeholder="请输入权限字符" maxlength="100" />
        </el-form-item>
        <el-form-item label="显示顺序" prop="roleSort">
          <el-input-number v-model="form.roleSort" :min="0" :max="9999" />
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

    <!-- 菜单权限分配 对话框 -->
    <el-dialog v-model="menuDialogVisible" title="菜单权限分配" width="450px" :close-on-click-modal="false">
      <el-tree
        ref="menuTreeRef"
        :data="menuTreeData"
        :props="{ label: 'name', children: 'children' }"
        node-key="id"
        show-checkbox
        default-expand-all
        :check-strictly="false"
      />
      <template #footer>
        <el-button @click="menuDialogVisible = false">取 消</el-button>
        <el-button type="primary" :loading="menuSubmitLoading" @click="handleMenuSubmit">确 定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="roleManage">
import { ref, reactive, onMounted, nextTick } from "vue";
import { ElMessage, ElMessageBox, FormInstance, FormRules } from "element-plus";
import { Delete, EditPen, CirclePlus, RefreshRight, Operation } from "@element-plus/icons-vue";
import {
  getRoleListApi,
  addRoleApi,
  editRoleApi,
  deleteRoleApi,
  changeRoleStatusApi,
  getRoleMenuTreeApi,
  getMenuTreeApi
} from "@/api/modules/system";
import type { System } from "@/api/interface";

const loading = ref(false);
const tableData = ref<System.Role.ResRole[]>([]);
const pageable = reactive({ pageNum: 1, pageSize: 10, total: 0 });

// 新增/编辑
const dialogVisible = ref(false);
const dialogTitle = ref("新增角色");
const submitLoading = ref(false);
const formRef = ref<FormInstance>();
const isEdit = ref(false);

const form = reactive<System.Role.Form>({
  roleName: "",
  roleKey: "",
  roleSort: "0",
  status: "0",
  remark: ""
});

const formRules: FormRules = {
  roleName: [{ required: true, message: "请输入角色名称", trigger: "blur" }],
  roleKey: [{ required: true, message: "请输入权限字符", trigger: "blur" }],
  roleSort: [{ required: true, message: "请输入显示顺序", trigger: "blur" }]
};

// 菜单权限分配
const menuDialogVisible = ref(false);
const menuTreeRef = ref();
const menuTreeData = ref<any[]>([]);
const menuSubmitLoading = ref(false);
const currentRoleId = ref<number>();

/** 获取角色列表 */
const fetchRoleList = async () => {
  loading.value = true;
  try {
    const res = await getRoleListApi({ pageNum: pageable.pageNum, pageSize: pageable.pageSize });
    if (res.rows) {
      tableData.value = res.rows;
      pageable.total = res.total || 0;
    }
  } catch {
    // handled by interceptor
  } finally {
    loading.value = false;
  }
};

/** 菜单树数据 */
const fetchMenuTreeData = async (roleId?: number) => {
  try {
    const res = await getMenuTreeApi();
    const menus = res.data || res || [];
    menuTreeData.value = buildMenuTree(menus);

    // 如果传了 roleId，设置已选中节点
    if (roleId) {
      const roleMenus = await getRoleMenuTreeApi(roleId);
      const checkedIds = ((roleMenus.data || roleMenus || []) as System.Menu.TreeNode[]).filter(n => n.checked).map(n => n.id);
      nextTick(() => {
        menuTreeRef.value?.setCheckedKeys(checkedIds);
      });
    }
  } catch {
    // ignore
  }
};

/** 转换 Ztree 格式为 el-tree 所需格式 */
const buildMenuTree = (nodes: System.Menu.TreeNode[]): any[] => {
  const map = new Map<number, any>();
  const roots: any[] = [];

  nodes.forEach(node => {
    map.set(node.id, { ...node, children: [] });
  });
  nodes.forEach(node => {
    const item = map.get(node.id)!;
    if (node.pId && map.has(node.pId)) {
      map.get(node.pId)!.children.push(item);
    } else {
      roots.push(item);
    }
  });

  return roots;
};

/** 新增 */
const handleAdd = () => {
  isEdit.value = false;
  dialogTitle.value = "新增角色";
  resetForm();
  dialogVisible.value = true;
};

/** 编辑 */
const handleEdit = (row: System.Role.ResRole) => {
  isEdit.value = true;
  dialogTitle.value = `编辑角色: ${row.roleName}`;
  form.roleId = row.roleId;
  form.roleName = row.roleName;
  form.roleKey = row.roleKey;
  form.roleSort = row.roleSort;
  form.status = row.status;
  form.remark = row.remark || "";
  dialogVisible.value = true;
};

/** 删除 */
const handleDelete = async (row: System.Role.ResRole) => {
  await ElMessageBox.confirm(`确认删除角色「${row.roleName}」吗？`, "删除确认", {
    type: "warning",
    confirmButtonText: "确认删除"
  });
  await deleteRoleApi(String(row.roleId));
  ElMessage.success("删除成功");
  fetchRoleList();
};

/** 状态切换 */
const handleStatusChange = async (row: System.Role.ResRole) => {
  try {
    await changeRoleStatusApi({ roleId: row.roleId, status: row.status });
    ElMessage.success("状态修改成功");
  } catch {
    row.status = row.status === "0" ? "1" : "0";
  }
};

/** 分配菜单权限 */
const handleAssignMenu = (row: System.Role.ResRole) => {
  currentRoleId.value = row.roleId;
  form.roleId = row.roleId;
  form.roleName = row.roleName;
  form.roleKey = row.roleKey;
  form.roleSort = row.roleSort;
  form.status = row.status;
  fetchMenuTreeData(row.roleId);
  menuDialogVisible.value = true;
};

/** 提交菜单权限 */
const handleMenuSubmit = async () => {
  const checkedKeys = menuTreeRef.value?.getCheckedKeys() || [];
  const halfCheckedKeys = menuTreeRef.value?.getHalfCheckedKeys() || [];
  const menuIds = [...checkedKeys, ...halfCheckedKeys].join(",");

  menuSubmitLoading.value = true;
  try {
    await editRoleApi({
      roleId: currentRoleId.value,
      roleName: form.roleName,
      roleKey: form.roleKey,
      roleSort: form.roleSort,
      status: form.status,
      menuIds
    });
    ElMessage.success("菜单权限分配成功");
    menuDialogVisible.value = false;
  } catch {
    // handled
  } finally {
    menuSubmitLoading.value = false;
  }
};

/** 提交 */
const handleSubmit = async () => {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;

  submitLoading.value = true;
  try {
    const api = isEdit.value ? editRoleApi : addRoleApi;
    await api(form);
    ElMessage.success(isEdit.value ? "修改成功" : "新增成功");
    dialogVisible.value = false;
    fetchRoleList();
  } catch {
    // handled by interceptor
  } finally {
    submitLoading.value = false;
  }
};

/** 重置表单 */
const resetForm = () => {
  form.roleId = undefined;
  form.roleName = "";
  form.roleKey = "";
  form.roleSort = "0";
  form.status = "0";
  form.remark = "";
  formRef.value?.clearValidate();
};

onMounted(() => {
  fetchRoleList();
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
}
</style>
