<template>
  <div class="card table-box">
    <el-tabs v-model="activeTab" @tab-change="fetchList">
      <el-tab-pane label="操作日志" name="operlog" />
      <el-tab-pane label="登录日志" name="logininfor" />
    </el-tabs>

    <div class="table-header">
      <el-input
        v-model="searchText"
        :placeholder="activeTab === 'operlog' ? '操作人员/模块' : '登录账号'"
        clearable
        style="width: 200px"
        @keyup.enter="fetchList"
      />
      <el-button :icon="Search" @click="fetchList">搜索</el-button>
      <el-button v-if="activeTab === 'operlog'" :icon="Delete" type="danger" plain @click="handleClean">清空</el-button>
      <el-button v-if="activeTab === 'logininfor'" :icon="Delete" type="danger" plain @click="handleClean">清空</el-button>
    </div>

    <el-table v-loading="loading" :data="tableData" border stripe>
      <!-- 操作日志列 -->
      <template v-if="activeTab === 'operlog'">
        <el-table-column prop="operId" label="日志ID" width="70" align="center" />
        <el-table-column prop="title" label="操作模块" min-width="120" />
        <el-table-column prop="operName" label="操作人员" width="100" align="center" />
        <el-table-column prop="operIp" label="IP" width="130" align="center" />
        <el-table-column prop="operUrl" label="请求地址" min-width="180" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="70" align="center">
          <template #default="{ row }"
            ><el-tag :type="row.status === 0 ? 'success' : 'danger'" size="small">{{
              row.status === 0 ? "正常" : "异常"
            }}</el-tag></template
          >
        </el-table-column>
        <el-table-column prop="costTime" label="耗时ms" width="80" align="center" />
        <el-table-column prop="operTime" label="操作时间" width="170" align="center" />
        <el-table-column label="操作" width="150" fixed="right" align="center">
          <template #default="{ row }">
            <el-button link type="primary" :icon="View" @click="handleDetail(row)">详情</el-button>
            <el-button link type="danger" :icon="Delete" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </template>
      <!-- 登录日志列 -->
      <template v-else>
        <el-table-column prop="loginName" label="登录账号" min-width="120" />
        <el-table-column prop="ipaddr" label="IP" width="130" align="center" />
        <el-table-column prop="loginLocation" label="登录地点" min-width="140" />
        <el-table-column prop="browser" label="浏览器" min-width="120" />
        <el-table-column prop="os" label="操作系统" width="100" align="center" />
        <el-table-column prop="status" label="状态" width="70" align="center">
          <template #default="{ row }"
            ><el-tag :type="row.status === '0' ? 'success' : 'danger'" size="small">{{
              row.status === "0" ? "成功" : "失败"
            }}</el-tag></template
          >
        </el-table-column>
        <el-table-column prop="msg" label="提示" min-width="140" show-overflow-tooltip />
        <el-table-column prop="loginTime" label="登录时间" width="170" align="center" />
        <el-table-column label="操作" width="100" fixed="right" align="center">
          <template #default="{ row }">
            <el-button link type="danger" :icon="Delete" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </template>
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

    <el-dialog v-model="detailVisible" title="操作日志详情" width="650px">
      <el-descriptions v-if="detailData" :column="2" border>
        <el-descriptions-item label="操作模块">{{ detailData.title }}</el-descriptions-item>
        <el-descriptions-item label="操作人员">{{ detailData.operName }}</el-descriptions-item>
        <el-descriptions-item label="请求地址">{{ detailData.operUrl }}</el-descriptions-item>
        <el-descriptions-item label="请求方式">-</el-descriptions-item>
        <el-descriptions-item label="IP地址">{{ detailData.operIp }}</el-descriptions-item>
        <el-descriptions-item label="操作地点">{{ detailData.operLocation }}</el-descriptions-item>
        <el-descriptions-item label="状态"
          ><el-tag :type="detailData.status === 0 ? 'success' : 'danger'" size="small">{{
            detailData.status === 0 ? "正常" : "异常"
          }}</el-tag></el-descriptions-item
        >
        <el-descriptions-item label="耗时">{{ detailData.costTime }}ms</el-descriptions-item>
        <el-descriptions-item label="请求参数" :span="2"
          ><div style="max-height: 150px; overflow: auto; white-space: pre-wrap; font-size: 12px">
            {{ detailData.operParam || "-" }}
          </div></el-descriptions-item
        >
        <el-descriptions-item label="错误信息" :span="2"
          ><div style="color: red; max-height: 100px; overflow: auto">{{ detailData.errorMsg || "-" }}</div></el-descriptions-item
        >
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="systemLog">
import { ref, reactive, onMounted } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { Search, Delete, View } from "@element-plus/icons-vue";
import {
  getOperlogListApi,
  deleteOperlogApi,
  cleanOperlogApi,
  getLogininforListApi,
  deleteLogininforApi,
  cleanLogininforApi
} from "@/api/modules/system";
import type { System } from "@/api/interface";

const activeTab = ref("operlog");
const loading = ref(false);
const tableData = ref<any[]>([]);
const pageable = reactive({ pageNum: 1, pageSize: 10, total: 0 });
const searchText = ref("");
const detailVisible = ref(false);
const detailData = ref<System.Log.ResOperlog | null>(null);

const fetchList = async () => {
  loading.value = true;
  const params: any = { pageNum: pageable.pageNum, pageSize: pageable.pageSize };
  if (searchText.value) params[activeTab.value === "operlog" ? "operName" : "loginName"] = searchText.value;
  try {
    const api = activeTab.value === "operlog" ? getOperlogListApi : getLogininforListApi;
    const r = await api(params);
    if (r.rows) {
      tableData.value = r.rows;
      pageable.total = r.total || 0;
    }
  } catch {
  } finally {
    loading.value = false;
  }
};

const handleDetail = (row: System.Log.ResOperlog) => {
  detailData.value = row;
  detailVisible.value = true;
};
const handleDelete = async (row: any) => {
  await ElMessageBox.confirm("确认删除该日志？", "删除", { type: "warning" });
  const api = activeTab.value === "operlog" ? deleteOperlogApi : deleteLogininforApi;
  const idKey = activeTab.value === "operlog" ? "operId" : "infoId";
  await api(String(row[idKey]));
  ElMessage.success("删除成功");
  fetchList();
};
const handleClean = async () => {
  await ElMessageBox.confirm("确认清空所有日志？", "清空", { type: "warning" });
  const api = activeTab.value === "operlog" ? cleanOperlogApi : cleanLogininforApi;
  await api();
  ElMessage.success("清空成功");
  fetchList();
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
  margin: 12px 0 16px;
}
</style>
