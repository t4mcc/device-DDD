<template>
  <div class="card table-box">
    <div class="table-header">
      <div class="header-button-lf">
        <el-button type="primary" :icon="CirclePlus" @click="handleAdd(0)">新增部门</el-button>
        <el-button :icon="Expand" @click="toggleExpand">{{ isExpandAll ? "折叠全部" : "展开全部" }}</el-button>
        <el-button :icon="RefreshRight" circle @click="fetchList" />
      </div>
    </div>

    <el-table
      v-loading="loading"
      :data="deptList"
      row-key="deptId"
      border
      stripe
      :tree-props="{ children: 'children' }"
      :default-expand-all="isExpandAll"
    >
      <el-table-column prop="deptName" label="部门名称" min-width="200" show-overflow-tooltip />
      <el-table-column prop="orderNum" label="排序" width="70" align="center" />
      <el-table-column prop="status" label="状态" width="80" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === '0' ? 'success' : 'danger'" size="small">{{
            row.status === "0" ? "正常" : "停用"
          }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="leader" label="负责人" width="100" align="center" />
      <el-table-column prop="phone" label="联系电话" width="130" align="center" />
      <el-table-column prop="createTime" label="创建时间" width="170" align="center" />
      <el-table-column label="操作" width="120" fixed="right" align="center">
        <template #default="{ row }">
          <el-dropdown @command="cmd => handleCommand(cmd, row)">
            <el-button link type="primary" :icon="Operation">操作</el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="edit" :icon="EditPen">编辑</el-dropdown-item>
                <el-dropdown-item command="detail" :icon="View">详情</el-dropdown-item>
                <el-dropdown-item command="addChild" :icon="CirclePlus">新增下级</el-dropdown-item>
                <el-dropdown-item command="delete" :icon="Delete" divided>删除</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
      </el-table-column>
    </el-table>

    <!-- 新增/编辑弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑部门' : '新增部门'"
      width="550px"
      :close-on-click-modal="false"
      @closed="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="上级部门">
          <el-tree-select
            v-model="form.parentId"
            :data="treeOptions"
            :props="{ label: 'label', children: 'children', value: 'value' }"
            check-strictly
            placeholder="无（顶级部门）"
            clearable
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="部门名称" prop="deptName">
          <el-input v-model="form.deptName" placeholder="请输入部门名称" maxlength="30" />
        </el-form-item>
        <el-form-item label="显示排序" prop="orderNum">
          <el-input-number v-model="form.orderNum" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item label="负责人">
          <el-input v-model="form.leader" placeholder="请输入负责人" maxlength="20" />
        </el-form-item>
        <el-form-item label="联系电话">
          <el-input v-model="form.phone" placeholder="请输入联系电话" maxlength="11" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="form.email" placeholder="请输入邮箱" maxlength="50" />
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

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" title="部门详情" width="550px">
      <el-descriptions v-if="detailData" :column="2" border>
        <el-descriptions-item label="部门名称">{{ detailData.deptName }}</el-descriptions-item>
        <el-descriptions-item label="显示排序">{{ detailData.orderNum }}</el-descriptions-item>
        <el-descriptions-item label="上级部门">{{ detailData.parentName || "无" }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="detailData.status === '0' ? 'success' : 'danger'" size="small">{{
            detailData.status === "0" ? "正常" : "停用"
          }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="负责人">{{ detailData.leader || "-" }}</el-descriptions-item>
        <el-descriptions-item label="联系电话">{{ detailData.phone || "-" }}</el-descriptions-item>
        <el-descriptions-item label="邮箱">{{ detailData.email || "-" }}</el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ detailData.createTime || "-" }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">{{ detailData.remark || "-" }}</el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailVisible = false">关 闭</el-button>
        <el-button type="primary" @click="editFromDetail">编 辑</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="departmentManage">
import { ref, reactive, onMounted } from "vue";
import { ElMessage, ElMessageBox, FormInstance, FormRules } from "element-plus";
import { Delete, EditPen, CirclePlus, Expand, RefreshRight, View, Operation } from "@element-plus/icons-vue";
import { getDeptListApi, addDeptApi, editDeptApi, deleteDeptApi } from "@/api/modules/system";
import type { System } from "@/api/interface";

const loading = ref(false);
const deptList = ref<System.Dept.ResDept[]>([]);
const isExpandAll = ref(true);

// 弹窗相关
const dialogVisible = ref(false);
const isEdit = ref(false);
const formRef = ref<FormInstance>();
const submitLoading = ref(false);
const treeOptions = ref<any[]>([]);
const form = reactive<System.Dept.Form>({
  parentId: 0,
  deptName: "",
  orderNum: 0,
  leader: "",
  phone: "",
  email: "",
  status: "0",
  remark: ""
});
const rules: FormRules = {
  deptName: [{ required: true, message: "请输入部门名称", trigger: "blur" }],
  orderNum: [{ required: true, message: "请输入显示排序", trigger: "blur" }]
};

// 详情弹窗
const detailVisible = ref(false);
const detailData = ref<System.Dept.ResDept | null>(null);

const buildTreeOptions = (depts: System.Dept.ResDept[]): any[] => {
  return depts.map(d => ({
    label: d.deptName,
    value: d.deptId,
    children: d.children?.length ? buildTreeOptions(d.children) : undefined
  }));
};

const fetchList = async () => {
  loading.value = true;
  try {
    const res = await getDeptListApi();
    const list = (Array.isArray(res) ? res : (res as any).data) || [];
    deptList.value = list;
    treeOptions.value = [{ label: "无（顶级部门）", value: 0 }, ...buildTreeOptions(list)];
  } catch {
    // handled
  } finally {
    loading.value = false;
  }
};

const findDept = (id: number): System.Dept.ResDept | null => {
  const search = (items: System.Dept.ResDept[]): System.Dept.ResDept | null => {
    for (const item of items) {
      if (item.deptId === id) return item;
      if (item.children) {
        const found = search(item.children);
        if (found) return found;
      }
    }
    return null;
  };
  return search(deptList.value);
};

const toggleExpand = () => {
  isExpandAll.value = !isExpandAll.value;
};

const handleAdd = (parentId: number) => {
  isEdit.value = false;
  form.parentId = parentId || 0;
  dialogVisible.value = true;
};

const handleEdit = (deptId: number) => {
  const dept = findDept(deptId);
  if (!dept) return;
  isEdit.value = true;
  form.deptId = dept.deptId;
  form.parentId = dept.parentId || 0;
  form.deptName = dept.deptName;
  form.orderNum = dept.orderNum;
  form.leader = dept.leader || "";
  form.phone = dept.phone || "";
  form.email = dept.email || "";
  form.status = dept.status;
  form.remark = dept.remark || "";
  dialogVisible.value = true;
};

const handleDetail = (row: System.Dept.ResDept) => {
  detailData.value = row;
  detailVisible.value = true;
};

const handleDelete = async (row: System.Dept.ResDept) => {
  await ElMessageBox.confirm(`确认删除部门「${row.deptName}」吗？`, "删除确认", { type: "warning" });
  await deleteDeptApi(row.deptId);
  ElMessage.success("删除成功");
  fetchList();
};

const handleCommand = (cmd: string, row: System.Dept.ResDept) => {
  if (cmd === "edit") handleEdit(row.deptId);
  else if (cmd === "detail") handleDetail(row);
  else if (cmd === "addChild") handleAdd(row.deptId);
  else if (cmd === "delete") handleDelete(row);
};

const editFromDetail = () => {
  detailVisible.value = false;
  if (detailData.value) handleEdit(detailData.value.deptId);
};

const handleSubmit = async () => {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;
  submitLoading.value = true;
  try {
    await (isEdit.value ? editDeptApi : addDeptApi)(form);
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
  form.deptId = undefined;
  form.parentId = 0;
  form.deptName = "";
  form.orderNum = 0;
  form.leader = "";
  form.phone = "";
  form.email = "";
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
  gap: 8px;
  margin-bottom: 16px;
}
</style>
