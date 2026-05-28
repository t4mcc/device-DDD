<template>
  <div class="card table-box">
    <div class="table-header">
      <div class="header-button-lf">
        <el-button type="primary" :icon="CirclePlus" @click="handleAdd">新增菜单</el-button>
        <el-button :icon="Expand" @click="toggleExpandAll">{{ isExpandAll ? "折叠全部" : "展开全部" }}</el-button>
        <el-button :icon="RefreshRight" circle @click="fetchMenuList" />
      </div>
    </div>

    <el-table
      ref="tableRef"
      v-loading="loading"
      :data="menuList"
      row-key="menuId"
      border
      stripe
      :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
      :default-expand-all="isExpandAll"
    >
      <el-table-column prop="menuName" label="菜单名称" min-width="200" show-overflow-tooltip />
      <el-table-column prop="icon" label="图标" width="80" align="center">
        <template #default="{ row }">
          <el-icon v-if="row.icon" :size="18"><component :is="row.icon.replace('el-icon-', '')" /></el-icon>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column prop="orderNum" label="排序" width="70" align="center" />
      <el-table-column prop="perms" label="权限标识" min-width="180" show-overflow-tooltip />
      <el-table-column prop="url" label="路由地址" min-width="160" show-overflow-tooltip />
      <el-table-column prop="menuType" label="类型" width="80" align="center">
        <template #default="{ row }">
          <el-tag :type="menuTypeTag(row.menuType)" size="small">{{ menuTypeLabel(row.menuType) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="visible" label="可见" width="70" align="center">
        <template #default="{ row }">
          <el-tag :type="row.visible === '0' ? 'success' : 'info'" size="small">{{
            row.visible === "0" ? "显示" : "隐藏"
          }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="220" fixed="right" align="center">
        <template #default="{ row }">
          <el-button link type="primary" :icon="EditPen" @click="handleEdit(row)">编辑</el-button>
          <el-button v-if="row.menuType !== 'F'" link type="success" :icon="CirclePlus" @click="handleAddChild(row)">
            新增
          </el-button>
          <el-button link type="danger" :icon="Delete" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 新增/编辑 对话框 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="600px" :close-on-click-modal="false" @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="100px">
        <el-form-item label="上级菜单" prop="parentId">
          <el-tree-select
            v-model="form.parentId"
            :data="menuTreeOptions"
            :props="{ label: 'label', children: 'children', value: 'value' }"
            check-strictly
            placeholder="无（一级菜单）"
            clearable
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="菜单类型" prop="menuType">
          <el-radio-group v-model="form.menuType" @change="onMenuTypeChange">
            <el-radio label="M">目录</el-radio>
            <el-radio label="C">菜单</el-radio>
            <el-radio label="F">按钮</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="form.menuType !== 'F'" label="菜单图标">
          <el-input v-model="form.icon" placeholder="如: el-icon-setting" />
        </el-form-item>
        <el-form-item :label="form.menuType === 'F' ? '按钮名称' : '菜单名称'" prop="menuName">
          <el-input v-model="form.menuName" placeholder="请输入名称" maxlength="50" />
        </el-form-item>
        <el-form-item label="显示排序" prop="orderNum">
          <el-input-number v-model="form.orderNum" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item v-if="form.menuType !== 'F'" label="路由地址" prop="url">
          <el-input v-model="form.url" placeholder="如: /system/menu" maxlength="200" />
        </el-form-item>
        <el-form-item v-if="form.menuType === 'C'" label="组件路径" prop="component">
          <el-input v-model="form.component" placeholder="如: system/menu/index" maxlength="255" />
        </el-form-item>
        <el-form-item v-if="form.menuType === 'F'" label="权限标识" prop="perms">
          <el-input v-model="form.perms" placeholder="如: system:menu:add" maxlength="100" />
        </el-form-item>
        <el-form-item v-if="form.menuType !== 'F'" label="是否外链">
          <el-radio-group v-model="form.target">
            <el-radio :value="''">否</el-radio>
            <el-radio value="_blank">是</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="form.menuType !== 'F'" label="显示状态">
          <el-radio-group v-model="form.visible">
            <el-radio value="0">显示</el-radio>
            <el-radio value="1">隐藏</el-radio>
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
  </div>
</template>

<script setup lang="ts" name="menuMange">
import { ref, reactive, onMounted, nextTick } from "vue";
import { ElMessage, ElMessageBox, FormInstance, FormRules } from "element-plus";
import { Delete, EditPen, CirclePlus, Expand, RefreshRight } from "@element-plus/icons-vue";
import { getMenuListApi, getMenuTreeApi, addMenuApi, editMenuApi, deleteMenuApi } from "@/api/modules/system";
import type { System } from "@/api/interface";

const tableRef = ref();
const loading = ref(false);
const isExpandAll = ref(true);
const menuList = ref<System.Menu.ResMenu[]>([]);
const dialogVisible = ref(false);
const dialogTitle = ref("新增菜单");
const submitLoading = ref(false);
const formRef = ref<FormInstance>();
const isEdit = ref(false);
const menuTreeOptions = ref<any[]>([]);

const form = reactive<System.Menu.Form & { component?: string }>({
  menuName: "",
  parentId: 0,
  orderNum: "0",
  menuType: "M",
  visible: "0",
  url: "",
  target: "",
  perms: "",
  icon: "",
  component: "",
  remark: ""
});

const formRules: FormRules = {
  menuName: [{ required: true, message: "请输入菜单名称", trigger: "blur" }],
  orderNum: [{ required: true, message: "请输入显示排序", trigger: "blur" }],
  menuType: [{ required: true, message: "请选择菜单类型", trigger: "change" }]
};

const menuTypeLabel = (type: string) => ({ M: "目录", C: "菜单", F: "按钮" })[type] || type;
const menuTypeTag = (type: string) => {
  const map: Record<string, string> = { M: "", C: "success", F: "warning" };
  return map[type] || "info";
};

/** 转换菜单列表为 el-tree-select 所需的格式 */
const toTreeOptions = (menus: System.Menu.ResMenu[]): any[] => {
  return menus
    .filter(m => m.menuType !== "F")
    .map(m => ({
      label: m.menuName,
      value: m.menuId,
      children: m.children ? toTreeOptions(m.children) : undefined
    }));
};

/** 获取菜单列表 */
const fetchMenuList = async () => {
  loading.value = true;
  try {
    const res = await getMenuListApi();
    menuList.value = res.data || res || [];
  } catch {
    // error handled by interceptor
  } finally {
    loading.value = false;
  }
};

/** 获取菜单树（供上级菜单选择） */
const fetchMenuTree = async () => {
  try {
    const res = await getMenuTreeApi();
    const data = res.data || res || [];
    menuTreeOptions.value = [
      { label: "主类目", value: 0 },
      ...toTreeOptions(
        data.map(
          (node: System.Menu.TreeNode) =>
            ({
              menuId: node.id,
              menuName: node.name,
              menuType: "M",
              children: []
            }) as System.Menu.ResMenu
        )
      )
    ];
    // 重新用原始数据构建 tree options
    const res2 = await getMenuListApi();
    const menus = res2.data || res2 || [];
    menuTreeOptions.value = [{ label: "主类目", value: 0 }, ...toTreeOptions(menus)];
  } catch {
    // ignore
  }
};

/** 切换展开/折叠 */
const toggleExpandAll = () => {
  isExpandAll.value = !isExpandAll.value;
  nextTick(() => {
    if (isExpandAll.value) {
      expandAllRows();
    }
  });
};

const expandAllRows = () => {
  const el = tableRef.value?.$el;
  if (!el) return;
  const rows = el.querySelectorAll(".el-table__row");
  rows.forEach((row: HTMLElement) => {
    const expandIcon = row.querySelector(".el-table__expand-icon");
    if (expandIcon && !expandIcon.classList.contains("el-table__expand-icon--expanded")) {
      (expandIcon as HTMLElement).click();
    }
  });
};

/** 类型切换时清空无关字段 */
const onMenuTypeChange = () => {
  form.url = "";
  form.perms = "";
  form.component = "";
  form.icon = "";
  form.target = "";
};

/** 新增顶级菜单 */
const handleAdd = () => {
  isEdit.value = false;
  dialogTitle.value = "新增菜单";
  resetForm();
  form.parentId = 0;
  form.menuType = "M";
  dialogVisible.value = true;
};

/** 新增子菜单 */
const handleAddChild = (row: System.Menu.ResMenu) => {
  isEdit.value = false;
  dialogTitle.value = `新增子菜单（上级: ${row.menuName}）`;
  resetForm();
  form.parentId = row.menuId;
  form.menuType = "M";
  dialogVisible.value = true;
};

/** 编辑 */
const handleEdit = (row: System.Menu.ResMenu) => {
  isEdit.value = true;
  dialogTitle.value = `编辑菜单: ${row.menuName}`;
  form.menuId = row.menuId;
  form.parentId = row.parentId || 0;
  form.menuName = row.menuName;
  form.menuType = row.menuType;
  form.icon = row.icon || "";
  form.orderNum = row.orderNum;
  form.url = row.url || "";
  form.target = row.target || "";
  form.perms = row.perms || "";
  form.visible = row.visible || "0";
  form.remark = row.remark || "";
  form.component = row.url || "";
  dialogVisible.value = true;
};

/** 删除 */
const handleDelete = async (row: System.Menu.ResMenu) => {
  await ElMessageBox.confirm(`确认删除菜单「${row.menuName}」及其子菜单吗？`, "删除确认", {
    type: "warning",
    confirmButtonText: "确认删除"
  });
  await deleteMenuApi(row.menuId);
  ElMessage.success("删除成功");
  fetchMenuList();
};

/** 提交 */
const handleSubmit = async () => {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;

  submitLoading.value = true;
  try {
    const api = isEdit.value ? editMenuApi : addMenuApi;
    const params: any = { ...form };
    // 按钮类型不需要 url/icon/target
    if (params.menuType === "F") {
      params.url = "";
      params.icon = "";
      params.target = "";
    }
    // 目录/菜单类型不需要 perms
    if (params.menuType !== "F") {
      params.perms = "";
    }
    // 删除不需要的字段
    delete params.component;

    await api(params as System.Menu.Form);
    ElMessage.success(isEdit.value ? "修改成功" : "新增成功");
    dialogVisible.value = false;
    fetchMenuList();
  } catch {
    // interceptor handles error
  } finally {
    submitLoading.value = false;
  }
};

/** 重置表单 */
const resetForm = () => {
  form.menuId = undefined;
  form.menuName = "";
  form.parentId = 0;
  form.orderNum = "0";
  form.menuType = "M";
  form.visible = "0";
  form.url = "";
  form.target = "";
  form.perms = "";
  form.icon = "";
  form.component = "";
  form.remark = "";
  formRef.value?.clearValidate();
};

onMounted(() => {
  fetchMenuList();
  fetchMenuTree();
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
:deep(.el-table .el-table__row--level-0 .el-table__expand-icon) {
  cursor: pointer;
}
</style>
