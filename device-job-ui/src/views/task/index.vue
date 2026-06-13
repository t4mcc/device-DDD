<template>
  <div class="dv-tsk" v-loading="loading">
    <header class="dv-tsk-hdr">
      <div class="dv-tsk-hdr-t">
        <div class="dv-tsk-hdr-l">
          <h1 class="dv-tsk-title">任务管理</h1>
          <p class="dv-tsk-sub">设备任务调度面板</p>
        </div>
        <div class="dv-tsk-hdr-r"></div>
      </div>
      <div class="dv-tsk-mtrs">
        <div v-for="s in stats" :key="s.label" class="dv-tsk-mtr" :class="s.cls">
          <span class="dv-tsk-mtr-v">{{ s.val }}</span>
          <span class="dv-tsk-mtr-l">{{ s.label }}</span>
          <div class="dv-tsk-mtr-tr"><div class="dv-tsk-mtr-f" :class="s.cls"></div></div>
        </div>
      </div>
      <div class="dv-tsk-flt">
        <label class="dv-tsk-flt-l">
          <svg
            width="13"
            height="13"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            stroke-width="1.8"
            stroke-linecap="round"
          >
            <line x1="4" y1="6" x2="20" y2="6" />
            <line x1="8" y1="12" x2="16" y2="12" />
            <line x1="10" y1="18" x2="14" y2="18" /></svg
          >状态
          <select v-model="filterStatus">
            <option value="">全部</option>
            <option v-for="s in statusOptions" :key="s" :value="s">{{ s }}</option>
          </select>
        </label>
        <label class="dv-tsk-flt-l">
          <svg
            width="13"
            height="13"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            stroke-width="1.8"
            stroke-linecap="round"
          >
            <polyline points="15 14 20 9 15 4" />
            <path d="M4 20v-7a4 4 0 0 1 4-4h12" /></svg
          >类型
          <select v-model="filterType">
            <option value="">全部</option>
            <option v-for="t in typeOptions" :key="t" :value="t">{{ t }}</option>
          </select>
        </label>
        <button class="dv-btn" @click="onFilterChange">
          <svg
            width="13"
            height="13"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            stroke-width="2"
            stroke-linecap="round"
          >
            <circle cx="11" cy="11" r="8" />
            <line x1="21" y1="21" x2="16.65" y2="16.65" /></svg
          >查询
        </button>
      </div>
    </header>

    <div class="dv-tsk-tbl-w">
      <table class="dv-tsk-tbl">
        <thead>
          <tr>
            <th class="dv-tsk-th ex"></th>
            <th class="dv-tsk-th">任务组</th>
            <th class="dv-tsk-th">类型</th>
            <th class="dv-tsk-th">状态</th>
            <th class="dv-tsk-th">设备ID</th>
            <th class="dv-tsk-th">创建时间</th>
            <th class="dv-tsk-th op">操作</th>
          </tr>
        </thead>
        <tbody>
          <template v-for="row in tableData" :key="row.id">
            <tr class="dv-tsk-tr" :class="{ on: expandedSet.has(row.id) }" @click="toggleExpand(row)">
              <td class="dv-tsk-td ex">
                <svg
                  class="dv-tsk-ch"
                  :class="{ on: expandedSet.has(row.id) }"
                  width="10"
                  height="10"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="2.5"
                  stroke-linecap="round"
                >
                  <polyline points="9 18 15 12 9 6" />
                </svg>
              </td>
              <td class="dv-tsk-td nm">{{ row.taskName }}</td>
              <td class="dv-tsk-td tp">
                <span class="dv-tsk-bdg" :class="typeCls(row.taskType)">{{ row.taskType }}</span>
              </td>
              <td class="dv-tsk-td st">
                <span class="dv-tsk-bdg" :class="statusCls(row.status)">{{ row.status }}</span>
              </td>
              <td class="dv-tsk-td mono">{{ row.deviceId ?? "-" }}</td>
              <td class="dv-tsk-td mono">{{ row.createTime }}</td>
              <td class="dv-tsk-td op">
                <button class="dv-tsk-act" @click.stop="detailRef?.openDialog(row)">
                  <svg
                    width="13"
                    height="13"
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    stroke-width="1.8"
                    stroke-linecap="round"
                  >
                    <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z" />
                    <circle cx="12" cy="12" r="3" /></svg
                  >详情
                </button>
              </td>
            </tr>
            <tr v-if="expandedSet.has(row.id)" class="dv-tsk-sub-tr">
              <td colspan="7" class="dv-tsk-sub-td">
                <div v-if="!row._children || !row._children.length" class="dv-tsk-none">暂无子任务</div>
                <table v-else class="dv-tsk-sub-tbl">
                  <thead>
                    <tr>
                      <th class="dv-tsk-th">子任务</th>
                      <th class="dv-tsk-th">状态</th>
                      <th class="dv-tsk-th">光盘ID</th>
                      <th class="dv-tsk-th">光驱ID</th>
                      <th class="dv-tsk-th">错误信息</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr v-for="sub in row._children" :key="sub.id" class="dv-tsk-sub-tr-r">
                      <td class="dv-tsk-td">
                        <span class="dv-tsk-sub-nm">{{ sub.taskName }}</span>
                        <span class="dv-tsk-step">{{ sub.stepCode }}</span>
                      </td>
                      <td class="dv-tsk-td st">
                        <span class="dv-tsk-bdg sm" :class="subCls(sub.status)">{{ sub.status || "PENDING" }}</span>
                      </td>
                      <td class="dv-tsk-td mono">{{ sub.discId ?? "-" }}</td>
                      <td class="dv-tsk-td mono">{{ sub.driveId ?? "-" }}</td>
                      <td class="dv-tsk-td">
                        <span v-if="sub.errorMessage" class="dv-tsk-err">{{ sub.errorMessage }}</span>
                        <span v-else class="dv-tsk-null">-</span>
                      </td>
                    </tr>
                  </tbody>
                </table>
              </td>
            </tr>
          </template>
          <tr v-if="!tableData.length">
            <td colspan="7" class="dv-tsk-empty">暂无任务数据</td>
          </tr>
        </tbody>
      </table>
    </div>

    <TaskDetailDialog ref="detailRef" />
  </div>
</template>

<script setup lang="ts" name="taskManage">
import { ref, computed, onMounted } from "vue";
import { getTaskGroupListApi, getTaskGroupListByStatusApi, getTaskGroupListByTypeApi } from "@/api/modules/system";
import TaskDetailDialog from "./detail.vue";

const loading = ref(false);
const tableData = ref<any[]>([]);

const filterStatus = ref("");
const filterType = ref("");

const statusOptions = ["INIT", "READY", "RUNNING", "COMPLETED", "FAILED"];
const typeOptions = ["BURN", "MIGRATE", "CLEANUP", "DEVICE_CONFIG"];

const expandedSet = ref(new Set<string>());

const stats = computed(() => {
  const m: Record<string, number> = {};
  tableData.value.forEach((t: any) => {
    m[t.status] = (m[t.status] || 0) + 1;
  });
  return [
    { val: tableData.value.length, label: "总计", cls: "all" },
    { val: m["INIT"] || 0, label: "INIT", cls: "init" },
    { val: m["READY"] || 0, label: "READY", cls: "ready" },
    { val: m["RUNNING"] || 0, label: "RUNNING", cls: "running" },
    { val: m["COMPLETED"] || 0, label: "COMPLETED", cls: "completed" },
    { val: m["FAILED"] || 0, label: "FAILED", cls: "failed" }
  ];
});

const detailRef = ref<any>(null);

function typeCls(t: string) {
  const m: Record<string, string> = { BURN: "gold", MIGRATE: "grn", CLEANUP: "gry", DEVICE_CONFIG: "gry" };
  return m[t] || "gry";
}

function statusCls(s: string) {
  const m: Record<string, string> = { INIT: "gry", READY: "gry", RUNNING: "gold", COMPLETED: "grn", FAILED: "red" };
  return m[s] || "gry";
}

function subCls(s: string) {
  const m: Record<string, string> = { PENDING: "gry", RUNNING: "gold", SUCCESS: "grn", FAILED: "red" };
  return m[s] || "gry";
}

async function fetchGroupList() {
  loading.value = true;
  try {
    const res: any = await getTaskGroupListApi();
    const raw: any[] = Array.isArray(res) ? res : res.data || [];
    tableData.value = raw;
    filterStatus.value = "";
    filterType.value = "";
    expandedSet.value = new Set();
  } finally {
    loading.value = false;
  }
}

async function toggleExpand(row: any) {
  const s = new Set(expandedSet.value);
  if (s.has(row.id)) {
    s.delete(row.id);
  } else {
    if (!row._children) {
      const res: any = await getTaskGroupChildrenApi(row.id);
      row._children = Array.isArray(res) ? res : res.data || [];
    }
    s.add(row.id);
  }
  expandedSet.value = s;
}

async function onFilterChange() {
  loading.value = true;
  try {
    let res: any;
    if (filterStatus.value) {
      res = await getTaskGroupListByStatusApi(filterStatus.value);
    } else if (filterType.value) {
      res = await getTaskGroupListByTypeApi(filterType.value);
    } else {
      res = await getTaskGroupListApi();
    }
    const raw: any[] = Array.isArray(res) ? res : res.data || [];
    tableData.value = raw;
    expandedSet.value = new Set();
  } finally {
    loading.value = false;
  }
}

onMounted(() => {
  fetchGroupList();
});
</script>

<style scoped>
@import url("https://fonts.googleapis.com/css2?family=Instrument+Sans:wght@400;500;600;700&family=JetBrains+Mono:wght@400;500;600&display=swap");

.dv-tsk {
  --c-bg: #0a0908;
  --c-s: #141210;
  --c-s2: #1c1916;
  --c-b: #282420;
  --c-b2: #322e29;
  --c-t: #e0dbd5;
  --c-t2: #857e76;
  --c-t3: #56504a;
  --c-gold: #c9a84c;
  --c-gs: rgba(201, 168, 76, 0.12);
  --c-gg: rgba(201, 168, 76, 0.25);
  --c-grn: #5ab06a;
  --c-gs2: rgba(90, 176, 106, 0.12);
  --c-rd: #d9554a;
  --c-rs: rgba(217, 85, 74, 0.12);
  --c-amb: #d9992a;
  --c-as: rgba(217, 153, 42, 0.12);
  --c-m: rgba(255, 255, 255, 0.04);
  --rad: 10px;
  --rad-s: 7px;
  --rad-xs: 5px;
  font-family:
    "Instrument Sans",
    system-ui,
    -apple-system,
    sans-serif;
  color: var(--c-t);
  background: var(--c-bg);
  min-height: 100%;
  padding: 24px 28px;
  display: flex;
  flex-direction: column;
  gap: 16px;
  position: relative;
}
.dv-tsk::before {
  content: "";
  position: fixed;
  inset: 0;
  background:
    radial-gradient(ellipse 70% 50% at 50% -5%, rgba(201, 168, 76, 0.04) 0%, transparent 70%),
    repeating-linear-gradient(0deg, transparent, transparent 1px, rgba(255, 255, 255, 0.006) 1px, rgba(255, 255, 255, 0.006) 2px);
  pointer-events: none;
  z-index: 0;
}
.dv-tsk > * {
  position: relative;
  z-index: 1;
}

.dv-tsk-hdr {
  background: var(--c-s);
  border: 1px solid var(--c-b);
  border-radius: var(--rad);
  padding: 18px 22px 14px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.dv-tsk-hdr-t {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
}
.dv-tsk-hdr-l {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.dv-tsk-title {
  font-size: 19px;
  font-weight: 700;
  letter-spacing: -0.3px;
  margin: 0;
  line-height: 1.2;
}
.dv-tsk-sub {
  font-size: 11px;
  color: var(--c-t3);
  font-weight: 500;
  letter-spacing: 0.4px;
  text-transform: uppercase;
  margin: 0;
}
.dv-tsk-hdr-r {
  display: flex;
  gap: 8px;
}

.dv-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 7px 15px;
  border-radius: var(--rad-s);
  border: 1px solid var(--c-b);
  background: var(--c-s2);
  color: var(--c-t);
  font-family: inherit;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.15s;
  white-space: nowrap;
  line-height: 1.4;
  outline: none;
}
.dv-btn:hover {
  border-color: var(--c-b2);
  background: #25221e;
}
.dv-btn:active {
  transform: scale(0.97);
}
.dv-btn:disabled {
  opacity: 0.35;
  cursor: not-allowed;
  transform: none;
}

.dv-tsk-mtrs {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 7px;
}
.dv-tsk-mtr {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 9px 13px;
  background: var(--c-bg);
  border-radius: var(--rad-s);
  position: relative;
  overflow: hidden;
}
.dv-tsk-mtr-v {
  font-family: "JetBrains Mono", monospace;
  font-size: 21px;
  font-weight: 600;
  color: var(--c-t);
  line-height: 1.2;
}
.dv-tsk-mtr-l {
  font-size: 10px;
  font-weight: 600;
  color: var(--c-t3);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}
.dv-tsk-mtr-tr {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  height: 2px;
  background: rgba(255, 255, 255, 0.04);
}
.dv-tsk-mtr-f {
  height: 100%;
  background: linear-gradient(90deg, var(--c-t3), transparent);
  transition: width 0.5s ease;
}
.dv-tsk-mtr.all .dv-tsk-mtr-v {
  color: var(--c-gold);
}
.dv-tsk-mtr.all .dv-tsk-mtr-f {
  background: linear-gradient(90deg, var(--c-gold), transparent);
}
.dv-tsk-mtr.init .dv-tsk-mtr-v {
  color: var(--c-t2);
}
.dv-tsk-mtr.ready .dv-tsk-mtr-v {
  color: var(--c-amb);
}
.dv-tsk-mtr.ready .dv-tsk-mtr-f {
  background: linear-gradient(90deg, var(--c-amb), transparent);
}
.dv-tsk-mtr.running .dv-tsk-mtr-v {
  color: var(--c-gold);
}
.dv-tsk-mtr.running .dv-tsk-mtr-f {
  background: linear-gradient(90deg, var(--c-gold), transparent);
}
.dv-tsk-mtr.completed .dv-tsk-mtr-v {
  color: var(--c-grn);
}
.dv-tsk-mtr.completed .dv-tsk-mtr-f {
  background: linear-gradient(90deg, var(--c-grn), transparent);
}
.dv-tsk-mtr.failed .dv-tsk-mtr-v {
  color: var(--c-rd);
}
.dv-tsk-mtr.failed .dv-tsk-mtr-f {
  background: linear-gradient(90deg, var(--c-rd), transparent);
}

.dv-tsk-flt {
  display: flex;
  gap: 10px;
}
.dv-tsk-flt-l {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
  font-weight: 600;
  color: var(--c-t3);
  text-transform: uppercase;
  letter-spacing: 0.3px;
}
.dv-tsk-flt-l select {
  padding: 5px 28px 5px 10px;
  border: 1px solid var(--c-b);
  border-radius: var(--rad-xs);
  font-family: inherit;
  font-size: 12px;
  color: var(--c-t);
  background: var(--c-bg);
  outline: none;
  cursor: pointer;
  appearance: none;
  -webkit-appearance: none;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='10' height='10' viewBox='0 0 24 24' fill='none' stroke='%23857e76' stroke-width='2.5' stroke-linecap='round'%3E%3Cpolyline points='6 9 12 15 18 9'/%3E%3C/svg%3E");
  background-repeat: no-repeat;
  background-position: right 8px center;
  transition: border-color 0.15s;
}
.dv-tsk-flt-l select:focus {
  border-color: var(--c-gold);
  box-shadow: 0 0 0 3px var(--c-gs);
}

.dv-tsk-tbl-w {
  background: var(--c-s);
  border: 1px solid var(--c-b);
  border-radius: var(--rad);
  overflow: hidden;
}
.dv-tsk-tbl {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
}
.dv-tsk-th {
  text-align: left;
  padding: 10px 14px;
  font-size: 10px;
  font-weight: 700;
  color: var(--c-t3);
  text-transform: uppercase;
  letter-spacing: 0.5px;
  background: var(--c-s2);
  border-bottom: 1px solid var(--c-b);
  white-space: nowrap;
}
.dv-tsk-th.ex {
  width: 34px;
  padding: 0;
}
.dv-tsk-th.op {
  width: 80px;
  text-align: center;
}
.dv-tsk-tr {
  cursor: pointer;
  transition: background 0.1s;
}
.dv-tsk-tr:hover {
  background: var(--c-m);
}
.dv-tsk-tr.on {
  background: rgba(201, 168, 76, 0.05);
}
.dv-tsk-td {
  padding: 11px 14px;
  border-bottom: 1px solid var(--c-b);
  font-size: 13px;
  color: var(--c-t);
}
.dv-tsk-td.ex {
  width: 34px;
  padding: 0 0 0 14px;
  text-align: left;
}
.dv-tsk-td.nm {
  font-weight: 600;
}
.dv-tsk-td.mono {
  font-family: "JetBrains Mono", monospace;
  font-size: 12px;
  color: var(--c-t2);
}
.dv-tsk-td.op {
  text-align: center;
}
.dv-tsk-ch {
  color: var(--c-t3);
  transition: transform 0.2s;
  vertical-align: middle;
}
.dv-tsk-ch.on {
  transform: rotate(90deg);
}

.dv-tsk-bdg {
  display: inline-block;
  padding: 2px 9px;
  border-radius: 100px;
  font-size: 10px;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.4px;
}
.dv-tsk-bdg.sm {
  font-size: 9px;
  padding: 1px 7px;
}
.dv-tsk-bdg.gold {
  background: var(--c-gs);
  color: var(--c-gold);
}
.dv-tsk-bdg.grn {
  background: var(--c-gs2);
  color: var(--c-grn);
}
.dv-tsk-bdg.red {
  background: var(--c-rs);
  color: var(--c-rd);
}
.dv-tsk-bdg.gry {
  background: var(--c-m);
  color: var(--c-t2);
}

.dv-tsk-act {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  border: none;
  background: none;
  color: var(--c-t2);
  font-family: inherit;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  padding: 3px 7px;
  border-radius: var(--rad-xs);
  transition: all 0.12s;
}
.dv-tsk-act:hover {
  color: var(--c-gold);
  background: var(--c-gs);
}

.dv-tsk-empty {
  padding: 32px 14px;
  text-align: center;
  color: var(--c-t3);
  font-size: 13px;
  font-weight: 500;
}

.dv-tsk-sub-tr {
  background: var(--c-bg);
}
.dv-tsk-sub-td {
  padding: 12px 14px 14px 44px;
  border-bottom: 1px solid var(--c-b);
}
.dv-tsk-sub-tbl {
  width: 100%;
  border-collapse: collapse;
  font-size: 12px;
}
.dv-tsk-sub-tbl .dv-tsk-th {
  background: transparent;
  border-bottom: 1px solid var(--c-b);
  padding: 7px 10px;
  font-size: 9px;
}
.dv-tsk-sub-tr-r {
  transition: background 0.1s;
}
.dv-tsk-sub-tr-r:hover {
  background: var(--c-m);
}
.dv-tsk-sub-tr-r:last-child .dv-tsk-td {
  border-bottom: none;
}
.dv-tsk-sub-tbl .dv-tsk-td {
  padding: 8px 10px;
  font-size: 12px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.03);
}
.dv-tsk-sub-nm {
  font-weight: 600;
  margin-right: 8px;
}
.dv-tsk-step {
  font-size: 10px;
  color: var(--c-t3);
  font-family: "JetBrains Mono", monospace;
  background: var(--c-m);
  padding: 1px 5px;
  border-radius: 3px;
}
.dv-tsk-err {
  color: var(--c-rd);
  font-size: 12px;
}
.dv-tsk-null {
  color: var(--c-t3);
}
.dv-tsk-none {
  padding: 16px 10px;
  text-align: center;
  color: var(--c-t3);
  font-size: 12px;
  font-weight: 500;
}

@media (max-width: 860px) {
  .dv-tsk {
    padding: 18px 20px;
  }
  .dv-tsk-mtrs {
    grid-template-columns: repeat(3, 1fr);
  }
}
@media (max-width: 600px) {
  .dv-tsk {
    padding: 12px;
  }
  .dv-tsk-mtrs {
    grid-template-columns: repeat(2, 1fr);
  }
  .dv-tsk-hdr-t {
    flex-direction: column;
    align-items: flex-start;
    gap: 10px;
  }
}
.dv-tsk-dtl-c {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px 16px;
  background: var(--c-s2);
  border: 1px solid var(--c-b);
  border-radius: var(--rad-s);
}
.dv-tsk-dtl-l {
  font-size: 11px;
  font-weight: 700;
  color: var(--c-t2);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}
.dv-tsk-dtl-v {
  font-size: 14px;
  font-weight: 600;
  color: var(--c-t);
}
.dv-tsk-dtl-v.mono {
  font-family: "JetBrains Mono", monospace;
  font-size: 13px;
  font-weight: 500;
}
.dv-tsk-dtl-sec {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid var(--c-b);
}
.dv-tsk-dtl-sec-h {
  font-weight: 700;
  font-size: 13px;
  color: var(--c-t);
  margin-bottom: 10px;
  display: flex;
  align-items: center;
  gap: 8px;
}
.dv-tsk-dtl-sec-h::before {
  content: "";
  width: 3px;
  height: 14px;
  background: var(--c-gold);
  border-radius: 2px;
}

.dv-ol {
  position: fixed;
  inset: 0;
  z-index: 1000;
  background: rgba(0, 0, 0, 0.6);
  backdrop-filter: blur(10px);
  display: flex;
  align-items: center;
  justify-content: center;
  animation: dvFi 0.15s ease;
}
.dv-mdl {
  background: var(--c-s);
  border: 1px solid var(--c-b);
  border-radius: var(--rad);
  width: 420px;
  max-width: 92vw;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.5);
  animation: dvSi 0.2s ease;
}
.dv-mdl-lg {
  width: 720px;
}
.dv-mdl-h {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18px 22px 0;
  font-size: 16px;
  font-weight: 700;
}
.dv-mdl-x {
  border: none;
  background: none;
  color: var(--c-t3);
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  display: flex;
}
.dv-mdl-x:hover {
  background: var(--c-m);
  color: var(--c-t);
}
.dv-mdl-b {
  padding: 18px 22px;
  display: flex;
  flex-direction: column;
  gap: 13px;
}
.dv-mdl-f {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  padding: 0 22px 18px;
}
.dv-fl {
  display: flex;
  flex-direction: column;
  gap: 5px;
}
.dv-fl > span {
  font-size: 11px;
  font-weight: 600;
  color: var(--c-t3);
  text-transform: uppercase;
  letter-spacing: 0.4px;
}
.dv-fl input,
.dv-fl select {
  padding: 8px 11px;
  border: 1px solid var(--c-b);
  border-radius: var(--rad-xs);
  font-family: inherit;
  font-size: 14px;
  color: var(--c-t);
  background: var(--c-bg);
  outline: none;
  transition: border-color 0.15s;
}
.dv-fl input:focus,
.dv-fl select:focus {
  border-color: var(--c-gold);
  box-shadow: 0 0 0 3px var(--c-gs);
}
.dv-fl input::placeholder {
  color: var(--c-t3);
}
.dv-fl select {
  cursor: pointer;
  appearance: none;
  -webkit-appearance: none;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='12' height='12' viewBox='0 0 24 24' fill='none' stroke='%23857e76' stroke-width='2.5' stroke-linecap='round'%3E%3Cpolyline points='6 9 12 15 18 9'/%3E%3C/svg%3E");
  background-repeat: no-repeat;
  background-position: right 10px center;
}

@keyframes dvFi {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}
@keyframes dvSi {
  from {
    opacity: 0;
    transform: scale(0.94);
  }
  to {
    opacity: 1;
    transform: scale(1);
  }
}

@media (max-width: 860px) {
  .dv-tsk {
    padding: 18px 20px;
  }
  .dv-tsk-mtrs {
    grid-template-columns: repeat(3, 1fr);
  }
}
@media (max-width: 600px) {
  .dv-tsk {
    padding: 12px;
  }
  .dv-tsk-mtrs {
    grid-template-columns: repeat(2, 1fr);
  }
  .dv-tsk-dtl-g {
    grid-template-columns: 1fr;
  }
  .dv-tsk-hdr-t {
    flex-direction: column;
    align-items: flex-start;
    gap: 10px;
  }
  .dv-mdl-lg {
    width: 100%;
  }
}
</style>
