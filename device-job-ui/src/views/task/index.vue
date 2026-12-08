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
            <line x1="10" y1="18" x2="14" y2="18" />
          </svg>
          状态
          <select v-model="filterStatus">
            <option value="">全部</option>
            <option v-for="s in statusOptions" :key="s" :value="s">{{ statusLabel(s) }}</option>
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
            <path d="M4 20v-7a4 4 0 0 1 4-4h12" />
          </svg>
          类型
          <select v-model="filterType">
            <option value="">全部</option>
            <option v-for="t in typeOptions" :key="t" :value="t">{{ typeLabel(t) }}</option>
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
            <line x1="21" y1="21" x2="16.65" y2="16.65" />
          </svg>
          查询
        </button>
        <button class="dv-btn" @click="resetFilters">重置</button>
      </div>
    </header>

    <div class="dv-tsk-tbl-w">
      <table class="dv-tsk-tbl">
        <thead>
          <tr>
            <th class="dv-tsk-th ex"></th>
            <th class="dv-tsk-th">任务编码</th>
            <th class="dv-tsk-th">类型</th>
            <th class="dv-tsk-th">状态</th>
            <th class="dv-tsk-th">任务参数</th>
            <th class="dv-tsk-th">创建时间</th>
            <th class="dv-tsk-th op">操作</th>
          </tr>
        </thead>
        <tbody>
          <template v-for="row in tableData" :key="row.taskId">
            <tr class="dv-tsk-tr" :class="{ on: expandedSet.has(row.taskId) }" @click="toggleExpand(row)">
              <td class="dv-tsk-td ex">
                <svg
                  class="dv-tsk-ch"
                  :class="{ on: expandedSet.has(row.taskId) }"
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
              <td class="dv-tsk-td nm">{{ taskCode(row) }}</td>
              <td class="dv-tsk-td tp">
                <span class="dv-tsk-bdg" :class="typeCls(row.taskType)">{{ typeLabel(row.taskType) }}</span>
              </td>
              <td class="dv-tsk-td st">
                <span class="dv-tsk-bdg" :class="statusCls(row.status)">{{ statusLabel(row.status) }}</span>
              </td>
              <td class="dv-tsk-td mono">{{ specSummary(row) }}</td>
              <td class="dv-tsk-td mono">{{ formatTime(row.createTime) }}</td>
              <td class="dv-tsk-td op">
                <button class="dv-tsk-act" @click.stop="detailRef?.openDialog(row.taskId)">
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
                    <circle cx="12" cy="12" r="3" />
                  </svg>
                  详情
                </button>
              </td>
            </tr>
            <tr v-if="expandedSet.has(row.taskId)" class="dv-tsk-sub-tr">
              <td colspan="7" class="dv-tsk-sub-td">
                <div v-if="!row._processes || !row._processes.length" class="dv-tsk-none">暂无流程记录</div>
                <table v-else class="dv-tsk-sub-tbl">
                  <thead>
                    <tr>
                      <th class="dv-tsk-th">流程ID</th>
                      <th class="dv-tsk-th">类型</th>
                      <th class="dv-tsk-th">状态</th>
                      <th class="dv-tsk-th">流程参数</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr v-for="p in row._processes" :key="p.processId" class="dv-tsk-sub-tr-r">
                      <td class="dv-tsk-td mono">{{ p.processId }}</td>
                      <td class="dv-tsk-td">
                        <span class="dv-tsk-sub-nm">{{ processTypeLabel(p.processType) }}</span>
                      </td>
                      <td class="dv-tsk-td st">
                        <span class="dv-tsk-bdg sm" :class="statusCls(p.status)">{{ statusLabel(p.status) }}</span>
                      </td>
                      <td class="dv-tsk-td mono">{{ processSpecSummary(p) }}</td>
                    </tr>
                  </tbody>
                </table>
              </td>
            </tr>
          </template>
          <tr v-if="!tableData.length">
            <td colspan="8" class="dv-tsk-empty">暂无任务数据</td>
          </tr>
        </tbody>
      </table>
      <div class="dv-tsk-pager" v-if="total > size">
        <button class="dv-tsk-pg" :disabled="page <= 1" @click="goPage(page - 1)">上一页</button>
        <span class="dv-tsk-pg-info">{{ page }} / {{ totalPages }}</span>
        <button class="dv-tsk-pg" :disabled="page >= totalPages" @click="goPage(page + 1)">下一页</button>
        <span class="dv-tsk-pg-total">共 {{ total }} 条</span>
      </div>
    </div>

    <TaskDetailDialog ref="detailRef" />
  </div>
</template>

<script setup lang="ts" name="taskManage">
import { computed, onMounted, ref } from "vue";
import { getTaskDetailApi, getTaskListApi, getTaskSummaryApi } from "@/api/modules/taskControl";
import type { TaskProcessVO, TaskSummaryVO, TaskVO } from "@/api/interface/deviceControl";
import TaskDetailDialog from "./detail.vue";

type TaskRow = TaskVO & { _processes?: TaskProcessVO[] };

const loading = ref(false);
const tableData = ref<TaskRow[]>([]);
const total = ref(0);
const page = ref(1);
const size = ref(20);
const filterStatus = ref("");
const filterType = ref("");
const detailRef = ref<any>(null);
const expandedSet = ref(new Set<number>());
const summary = ref<TaskSummaryVO>({
  total: 0,
  pending: 0,
  running: 0,
  success: 0,
  failed: 0,
  cancelled: 0
});

const statusOptions = ["PENDING", "RUNNING", "SUCCESS", "FAILED", "CANCELLED"];
const typeOptions = [
  "BURN",
  "SCAN",
  "MIGRATE",
  "MOVE",
  "OPEN_MAGAZINE",
  "CLOSE_MAGAZINE",
  "PICK_DISC",
  "PLACE_DISC",
  "EJECT_TRAY",
  "RETRACT_TRAY",
  "ROTATE_DRUM",
  "HOME_DRUM",
  "MOVE_ROBOT_ARM",
  "HOME_ROBOT_ARM",
  "CLEAR_ROBOT_FAULT",
  "CLEAR_DRIVE_FAULT",
  "CLEAN"
];

const TYPE_LABELS: Record<string, string> = {
  BURN: "刻录",
  SCAN: "扫描",
  MIGRATE: "回迁",
  MOVE: "移盘",
  OPEN_MAGAZINE: "拉开盘匣",
  CLOSE_MAGAZINE: "关闭盘匣",
  PICK_DISC: "机械手取盘",
  PLACE_DISC: "机械手放盘",
  EJECT_TRAY: "弹出抽片",
  RETRACT_TRAY: "收回抽片",
  ROTATE_DRUM: "转筒旋转",
  HOME_DRUM: "转筒归位",
  MOVE_ROBOT_ARM: "机械手移动",
  HOME_ROBOT_ARM: "机械手归位",
  CLEAR_ROBOT_FAULT: "清除机械手故障",
  CLEAR_DRIVE_FAULT: "清除光驱故障",
  CLEAN: "文件清理"
};

const STATUS_LABELS: Record<string, string> = {
  PENDING: "待调度",
  RUNNING: "执行中",
  SUCCESS: "成功",
  FAILED: "失败",
  CANCELLED: "已取消"
};

const stats = computed(() => [
  { val: summary.value.total, label: "总计", cls: "all" },
  { val: summary.value.pending, label: "待调度", cls: "init" },
  { val: summary.value.running, label: "执行中", cls: "running" },
  { val: summary.value.success, label: "成功", cls: "completed" },
  { val: summary.value.failed, label: "失败", cls: "failed" },
  { val: summary.value.cancelled, label: "已取消", cls: "ready" }
]);

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / size.value)));

function typeLabel(t: string) {
  return TYPE_LABELS[t] || t;
}

function processTypeLabel(t: string) {
  return TYPE_LABELS[t] || t;
}

function statusLabel(s: string) {
  return STATUS_LABELS[s] || s;
}

function typeCls(t: string) {
  const m: Record<string, string> = { BURN: "gold", SCAN: "grn", MIGRATE: "grn", CLEAN: "gry" };
  return m[t] || "gry";
}

function statusCls(s: string) {
  const m: Record<string, string> = {
    PENDING: "gry",
    RUNNING: "gold",
    SUCCESS: "grn",
    FAILED: "red",
    CANCELLED: "gry"
  };
  return m[s] || "gry";
}

function taskCode(row: TaskVO) {
  return row.taskCode || `#${row.taskId}`;
}

function specSummary(row: TaskVO) {
  const spec = row.spec;
  if (!spec || !spec.params) return "无任务参数";
  const p = spec.params;
  switch (spec.type) {
    case "BURN":
    case "MIGRATE":
      return `盘 ${p.discId ?? "-"} / 驱 ${p.driveId ?? "-"} / 逻辑盘 ${p.logicalDiscId ?? "-"}`;
    case "SCAN":
    case "MOVE":
      return `盘 ${p.discId ?? "-"} / 驱 ${p.driveId ?? "-"}`;
    case "OPEN_MAGAZINE":
    case "CLOSE_MAGAZINE":
      return `盘匣 ${p.magazineId ?? "-"}`;
    case "PICK_DISC":
      return `光盘 ${p.discId ?? "-"}`;
    case "PLACE_DISC":
      return `盘 ${p.discId ?? "-"} / 驱 ${p.driveId ?? "-"} / 位置 ${positionSummary(p)}`;
    case "EJECT_TRAY":
    case "RETRACT_TRAY":
    case "CLEAR_DRIVE_FAULT":
      return `光驱 ${p.driveId ?? "-"}`;
    case "ROTATE_DRUM":
      return `目标列 ${p.targetColumn ?? "-"}`;
    case "MOVE_ROBOT_ARM":
      return `层 ${p.targetLayer ?? "-"} / 槽 ${p.targetSlot ?? "-"}`;
    case "CLEAN":
      return `文件 ${fileCount(p.fileIds)} 个`;
    default:
      return "无任务参数";
  }
}

function processSpecSummary(row: TaskProcessVO) {
  const spec = row.spec;
  if (!spec || !spec.params) return "无流程参数";
  const p = spec.params;
  switch (spec.type) {
    case "BURN":
    case "FETCH":
      return `盘 ${p.discId ?? "-"} / 驱 ${p.driveId ?? "-"} / 逻辑盘 ${p.logicalDiscId ?? "-"}`;
    case "SCAN":
      return `盘 ${p.discId ?? "-"} / 驱 ${p.driveId ?? "-"}`;
    case "MOVE":
      return `盘 ${p.discId ?? "-"} / 设备 ${p.deviceId ?? "-"} / ${p.sourceLocation ?? "-"} -> ${p.targetLocation ?? "-"}`;
    case "FLIP":
      return `盘 ${p.discId ?? "-"} / 面 ${p.side ?? "-"}`;
    default:
      return "无流程参数";
  }
}

function positionSummary(params: Record<string, any>) {
  const values = [params.targetColumn, params.targetLayer, params.targetMagazineSlot, params.targetDiscSlot].filter(
    value => value !== null && value !== undefined
  );
  return values.length ? values.join("-") : "-";
}

function fileCount(fileIds: any) {
  if (Array.isArray(fileIds)) return fileIds.length;
  if (typeof fileIds === "string" && fileIds.trim()) {
    return fileIds.split(",").filter(value => value.trim()).length;
  }
  return 0;
}

function formatTime(value?: string | null) {
  if (!value) return "-";
  return String(value).replace("T", " ").slice(0, 19);
}

async function fetchList() {
  loading.value = true;
  try {
    const res = await getTaskListApi({
      status: filterStatus.value || undefined,
      taskType: filterType.value || undefined,
      page: page.value,
      size: size.value
    });
    tableData.value = (res.items || []).map(row => ({ ...row }));
    total.value = res.total || 0;
  } catch {
    tableData.value = [];
    total.value = 0;
  } finally {
    loading.value = false;
  }
}

async function fetchSummary() {
  try {
    summary.value = await getTaskSummaryApi();
  } catch {
    // 汇总失败时保留上一次值，列表仍可使用
  }
}

async function toggleExpand(row: TaskRow) {
  const next = new Set(expandedSet.value);
  if (next.has(row.taskId)) {
    next.delete(row.taskId);
  } else {
    if (!row._processes) {
      try {
        const detail = await getTaskDetailApi(row.taskId);
        row._processes = detail.processes || [];
      } catch {
        row._processes = [];
      }
    }
    next.add(row.taskId);
  }
  expandedSet.value = next;
}

async function onFilterChange() {
  page.value = 1;
  expandedSet.value = new Set();
  await fetchList();
}

async function resetFilters() {
  filterStatus.value = "";
  filterType.value = "";
  page.value = 1;
  expandedSet.value = new Set();
  await fetchList();
}

async function goPage(nextPage: number) {
  if (nextPage < 1 || nextPage > totalPages.value) return;
  page.value = nextPage;
  expandedSet.value = new Set();
  await fetchList();
}

onMounted(() => {
  void fetchList();
  void fetchSummary();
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
.dv-tsk-pager {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
  padding: 12px 4px 0;
  color: var(--c-t2);
  font-size: 12px;
}
.dv-tsk-pg {
  border: 1px solid var(--c-b);
  background: var(--c-s2);
  color: var(--c-t);
  border-radius: var(--rad-xs);
  padding: 5px 10px;
  cursor: pointer;
}
.dv-tsk-pg:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}
.dv-tsk-pg-total {
  color: var(--c-t3);
}
</style>
