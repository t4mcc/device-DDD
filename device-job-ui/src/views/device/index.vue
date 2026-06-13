<template>
  <div class="dv" v-loading="loading">
    <header class="dv-hdr">
      <div class="dv-hdr-t">
        <div class="dv-hdr-l">
          <h1 class="dv-hdr-title">设备控制台</h1>
          <p class="dv-hdr-sub">光存储设备管理面板</p>
        </div>
        <div class="dv-hdr-r">
          <button class="dv-btn dv-btn-gh" @click="handleSync">
            <svg
              width="14"
              height="14"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="2.2"
              stroke-linecap="round"
            >
              <path d="M1 4v6h6" />
              <path d="M23 20v-6h-6" />
              <path d="M20.49 9A9 9 0 0 0 5.64 5.64L1 10" />
              <path d="M22 14l-4.64 4.36A9 9 0 0 1 3.51 15" /></svg
            >同步
          </button>
          <button class="dv-btn dv-btn-gold" @click="handleAdd">
            <svg
              width="14"
              height="14"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="2.2"
              stroke-linecap="round"
            >
              <path d="M12 5v14" />
              <path d="M5 12h14" /></svg
            >添加设备
          </button>
        </div>
      </div>
      <div class="dv-mtrs">
        <div v-for="m in metrics" :key="m.label" class="dv-mtr">
          <span class="dv-mtr-v">{{ m.val }}</span>
          <span class="dv-mtr-l">{{ m.label }}</span>
          <div class="dv-mtr-tr"><div class="dv-mtr-f" :style="{ width: m.pct + '%' }"></div></div>
        </div>
      </div>
      <div class="dv-rack">
        <div class="dv-rack-label">
          <svg
            width="13"
            height="13"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            stroke-width="1.6"
            stroke-linecap="round"
          >
            <rect x="4" y="2" width="16" height="20" rx="2" />
            <line x1="4" y1="8" x2="20" y2="8" />
            <line x1="4" y1="14" x2="20" y2="14" />
          </svg>
          <span>设备机箱</span>
          <span class="dv-rack-c">{{ devices.length }}</span>
        </div>
        <div class="dv-rack-b" v-if="devices.length">
          <button
            v-for="dev in devices"
            :key="dev.id"
            class="dv-blade"
            :class="{ on: activeId === dev.id }"
            @click="selectDevice(dev.id)"
          >
            <div class="dv-blade-dot" :class="(dev.status || 'idle').toLowerCase()"></div>
            <div class="dv-blade-b">
              <span class="dv-blade-n">{{ dev.deviceName || dev.deviceCode }}</span>
              <span class="dv-blade-c">{{ dev.deviceCode }}</span>
            </div>
          </button>
        </div>
        <div v-else class="dv-rack-empty">暂无设备，点击「添加设备」开始</div>
      </div>
    </header>

    <template v-if="activeDev">
      <div class="dv-body">
        <section class="dv-sec">
          <div class="dv-sec-h" style="cursor: default">
            <svg
              width="15"
              height="15"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="1.8"
              stroke-linecap="round"
            >
              <rect x="2" y="3" width="20" height="14" rx="2" />
              <line x1="8" y1="21" x2="16" y2="21" />
              <line x1="12" y1="17" x2="12" y2="21" />
            </svg>
            <span>设备信息</span>
            <div class="dv-sp"></div>
            <div class="dv-acts">
              <button class="dv-btn dv-btn-xs dv-btn-gld" @click="handleCreateTask('BURN')">
                <svg
                  width="11"
                  height="11"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="2.2"
                  stroke-linecap="round"
                >
                  <circle cx="12" cy="12" r="5" />
                  <path d="M12 1v2" />
                  <path d="M12 21v2" />
                  <path d="M4.22 4.22l1.42 1.42" />
                  <path d="M18.36 18.36l1.42 1.42" />
                  <path d="M1 12h2" />
                  <path d="M21 12h2" />
                  <path d="M4.22 19.78l1.42-1.42" />
                  <path d="M18.36 5.64l1.42-1.42" /></svg
                >刻录
              </button>
              <button class="dv-btn dv-btn-xs dv-btn-amb" @click="handleCreateTask('MIGRATE')">
                <svg
                  width="11"
                  height="11"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="2.2"
                  stroke-linecap="round"
                >
                  <polyline points="15 14 20 9 15 4" />
                  <path d="M4 20v-7a4 4 0 0 1 4-4h12" /></svg
                >回迁
              </button>
              <button class="dv-btn dv-btn-xs dv-btn-ros" @click="handleCreateTask('CLEANUP')">
                <svg
                  width="11"
                  height="11"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="2.2"
                  stroke-linecap="round"
                >
                  <path d="M3 6h18" />
                  <path d="M8 6V4a1 1 0 0 1 1-1h6a1 1 0 0 1 1 1v2" />
                  <path d="M19 6l-.867 12.142A2 2 0 0 1 16.138 20H7.862a2 2 0 0 1-1.995-1.858L5 6" /></svg
                >清理
              </button>
            </div>
          </div>
          <div class="dv-sec-b">
            <div class="dv-info-g">
              <div class="dv-info-c">
                <span class="dv-info-l">ID</span><span class="dv-info-v mono">{{ activeDev.id }}</span>
              </div>
              <div class="dv-info-c">
                <span class="dv-info-l">编码</span><span class="dv-info-v mono">{{ activeDev.deviceCode }}</span>
              </div>
              <div class="dv-info-c">
                <span class="dv-info-l">名称</span><span class="dv-info-v">{{ activeDev.deviceName }}</span>
              </div>
              <div class="dv-info-c">
                <span class="dv-info-l">主机</span><span class="dv-info-v mono">{{ activeDev.host }}</span>
              </div>
              <div class="dv-info-c">
                <span class="dv-info-l">端口</span><span class="dv-info-v mono">{{ activeDev.port }}</span>
              </div>
              <div class="dv-info-c">
                <span class="dv-info-l">状态</span
                ><span class="dv-badge" :class="(activeDev.status || 'idle').toLowerCase()">{{
                  activeDev.status || "空闲"
                }}</span>
              </div>
            </div>
          </div>
        </section>

        <section class="dv-sec">
          <div class="dv-sec-h" @click="toggleSec('magazines')">
            <svg
              class="dv-ch"
              :class="{ on: secs.magazines }"
              width="11"
              height="11"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="2.5"
              stroke-linecap="round"
            >
              <polyline points="9 18 15 12 9 6" />
            </svg>
            <svg
              width="15"
              height="15"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="1.8"
              stroke-linecap="round"
            >
              <rect x="2" y="4" width="20" height="16" rx="2" />
              <line x1="2" y1="10" x2="22" y2="10" />
            </svg>
            <span>盘匣</span>
            <span class="dv-pill">{{ magazines.length }}</span>
            <div class="dv-sp"></div>
            <span class="dv-tg">{{ secs.magazines ? "收起" : "展开" }}</span>
          </div>
          <div v-show="secs.magazines" class="dv-sec-b">
            <div v-if="!magazines.length" class="dv-none">暂无盘匣</div>
            <div v-for="mag in magazines" :key="mag.id" class="dv-mag">
              <div class="dv-mag-h" @click="toggleMag(mag.id)">
                <svg
                  class="dv-ch sm"
                  :class="{ on: openMags.has(mag.id) }"
                  width="9"
                  height="9"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="2.5"
                  stroke-linecap="round"
                >
                  <polyline points="9 18 15 12 9 6" />
                </svg>
                <div class="dv-mag-pic">
                  <svg
                    width="28"
                    height="22"
                    viewBox="0 0 40 32"
                    fill="none"
                    stroke="currentColor"
                    stroke-width="1.6"
                    stroke-linecap="round"
                  >
                    <rect x="2" y="4" width="36" height="24" rx="3" />
                    <line x1="2" y1="13" x2="38" y2="13" />
                  </svg>
                </div>
                <div class="dv-mag-b">
                  <span class="dv-mag-n">{{ mag.magazineName || mag.magazineCode }}</span>
                  <span class="dv-mag-m">{{ mag.magazineCode }} · {{ discsByMagazine(mag.id).length }} 张</span>
                </div>
              </div>
              <div v-show="openMags.has(mag.id)" class="dv-ds">
                <div v-if="!discsByMagazine(mag.id).length" class="dv-none cp">暂无光盘</div>
                <div v-for="d in discsByMagazine(mag.id)" :key="d.id" class="dv-d" :class="{ rw: d.writable }">
                  <div class="dv-d-pic">
                    <svg width="24" height="24" viewBox="0 0 32 32" fill="none" stroke="currentColor" stroke-width="1.6">
                      <circle cx="16" cy="16" r="14" />
                      <circle cx="16" cy="16" r="3.5" fill="currentColor" opacity="0.3" />
                    </svg>
                  </div>
                  <div class="dv-d-b">
                    <span class="dv-d-no">{{ d.discNo }}</span>
                    <span class="dv-d-ty">{{ d.discType || "-" }}</span>
                  </div>
                  <span class="dv-d-bg" :class="d.writable ? 'w' : 'r'">{{ d.writable ? "RW" : "ROM" }}</span>
                </div>
              </div>
            </div>
          </div>
        </section>

        <section class="dv-sec">
          <div class="dv-sec-h" @click="toggleSec('drives')">
            <svg
              class="dv-ch"
              :class="{ on: secs.drives }"
              width="11"
              height="11"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="2.5"
              stroke-linecap="round"
            >
              <polyline points="9 18 15 12 9 6" />
            </svg>
            <svg
              width="15"
              height="15"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="1.8"
              stroke-linecap="round"
            >
              <rect x="4" y="6" width="16" height="12" rx="1" />
              <circle cx="12" cy="12" r="4" />
              <circle cx="12" cy="12" r="1.5" fill="currentColor" />
            </svg>
            <span>光驱</span>
            <span class="dv-pill">{{ drives.length }}</span>
            <div class="dv-sp"></div>
            <div class="dv-acts" v-if="secs.drives" @click.stop>
              <label class="dv-cb"
                ><input type="checkbox" :checked="allChk" :indeterminate="indet" @change="chkAll($event.target.checked)" /><span
                  >全选</span
                ></label
              >
              <button class="dv-btn dv-btn-xs dv-btn-gld" :disabled="!selDr.length" @click="handleCreateTask('BURN')">
                刻录
              </button>
              <button class="dv-btn dv-btn-xs dv-btn-amb" :disabled="!selDr.length" @click="handleCreateTask('MIGRATE')">
                回迁
              </button>
              <button class="dv-btn dv-btn-xs dv-btn-ros" :disabled="!selDr.length" @click="handleCreateTask('CLEANUP')">
                清理
              </button>
              <span v-if="selDr.length" class="dv-sn">{{ selDr.length }}</span>
            </div>
            <span class="dv-tg">{{ secs.drives ? "收起" : "展开" }}</span>
          </div>
          <div v-show="secs.drives" class="dv-sec-b">
            <div v-if="!drives.length" class="dv-none">暂无光驱</div>
            <div class="dv-drv-g">
              <div v-for="d in drives" :key="d.id" class="dv-drv" :class="{ sel: selDr.includes(d.id) }" @click="toggleDr(d.id)">
                <div class="dv-drv-c"><input type="checkbox" :checked="selDr.includes(d.id)" @click.stop /></div>
                <div class="dv-drv-photo">
                  <svg
                    width="64"
                    height="40"
                    viewBox="0 0 120 72"
                    fill="none"
                    stroke="currentColor"
                    stroke-width="1.3"
                    stroke-linecap="round"
                  >
                    <rect x="3" y="3" width="114" height="66" rx="4" />
                    <rect x="14" y="18" width="26" height="36" rx="3" />
                    <circle cx="85" cy="36" r="15" />
                    <circle cx="85" cy="36" r="3.5" fill="currentColor" opacity="0.4" />
                    <line x1="76" y1="7" x2="104" y2="7" stroke-width="0.8" opacity="0.5" />
                  </svg>
                </div>
                <span class="dv-drv-n">{{ d.driveName || d.driveCode }}</span>
                <span class="dv-drv-cd">{{ d.driveCode }}</span>
                <span class="dv-drv-st" :class="(d.status || 'idle').toLowerCase()">{{ d.status || "空闲" }}</span>
              </div>
            </div>
          </div>
        </section>

        <section class="dv-sec">
          <div class="dv-sec-h" @click="toggleSec('robots')">
            <svg
              class="dv-ch"
              :class="{ on: secs.robots }"
              width="11"
              height="11"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="2.5"
              stroke-linecap="round"
            >
              <polyline points="9 18 15 12 9 6" />
            </svg>
            <svg
              width="15"
              height="15"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              stroke-width="1.8"
              stroke-linecap="round"
            >
              <rect x="4" y="11" width="16" height="10" rx="2" />
              <circle cx="12" cy="6" r="3" />
              <line x1="12" y1="9" x2="12" y2="11" />
              <line x1="8" y1="21" x2="6" y2="24" />
              <line x1="16" y1="21" x2="18" y2="24" />
            </svg>
            <span>机械手</span>
            <span class="dv-pill">{{ robots.length }}</span>
            <div class="dv-sp"></div>
            <span class="dv-tg">{{ secs.robots ? "收起" : "展开" }}</span>
          </div>
          <div v-show="secs.robots" class="dv-sec-b">
            <div v-if="!robots.length" class="dv-none">暂无机械手</div>
            <div class="dv-rbt-g">
              <div v-for="r in robots" :key="r.id" class="dv-rbt">
                <div class="dv-rbt-photo">
                  <svg
                    width="40"
                    height="40"
                    viewBox="0 0 80 64"
                    fill="none"
                    stroke="currentColor"
                    stroke-width="1.5"
                    stroke-linecap="round"
                  >
                    <rect x="28" y="22" width="24" height="30" rx="3" />
                    <line x1="40" y1="22" x2="40" y2="8" />
                    <circle cx="40" cy="6" r="4" />
                    <line x1="30" y1="38" x2="14" y2="54" />
                    <line x1="50" y1="38" x2="66" y2="54" />
                    <rect x="8" y="48" width="14" height="12" rx="2" />
                    <rect x="58" y="48" width="14" height="12" rx="2" />
                  </svg>
                </div>
                <div class="dv-rbt-led" :class="(r.status || 'idle').toLowerCase()"></div>
                <span class="dv-rbt-n">{{ r.robotName || r.robotCode }}</span>
                <span class="dv-rbt-c">{{ r.robotCode }}</span>
                <span class="dv-rbt-st" :class="(r.status || 'idle').toLowerCase()">{{ r.status || "空闲" }}</span>
              </div>
            </div>
          </div>
        </section>
      </div>
    </template>

    <Teleport to="body">
      <div class="dv-ol" v-if="dialogVisible" @click.self="dialogVisible = false">
        <div class="dv-mdl">
          <div class="dv-mdl-h">
            <span>添加设备</span
            ><button class="dv-mdl-x" @click="dialogVisible = false">
              <svg
                width="16"
                height="16"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="2"
                stroke-linecap="round"
              >
                <path d="M18 6L6 18M6 6l12 12" />
              </svg>
            </button>
          </div>
          <div class="dv-mdl-b">
            <label class="dv-fl"><span>设备名称</span><input v-model="form.deviceName" placeholder="请输入设备名称" /></label>
            <label class="dv-fl"><span>主机地址</span><input v-model="form.host" placeholder="请输入主机地址" /></label>
            <label class="dv-fl"><span>端口号</span><input type="number" v-model.number="form.port" placeholder="8080" /></label>
          </div>
          <div class="dv-mdl-f">
            <button class="dv-btn dv-btn-gh" @click="dialogVisible = false">取消</button>
            <button class="dv-btn dv-btn-gold" :disabled="saving" @click="handleSubmit">{{ saving ? "提交中…" : "提交" }}</button>
          </div>
        </div>
      </div>
      <div class="dv-ol" v-if="syncVisible" @click.self="syncVisible = false">
        <div class="dv-mdl">
          <div class="dv-mdl-h">
            <span>同步配置</span
            ><button class="dv-mdl-x" @click="syncVisible = false">
              <svg
                width="16"
                height="16"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="2"
                stroke-linecap="round"
              >
                <path d="M18 6L6 18M6 6l12 12" />
              </svg>
            </button>
          </div>
          <div class="dv-mdl-b">
            <label class="dv-fl"><span>设备编码</span><input v-model="syncForm.deviceCode" placeholder="请输入设备编码" /></label>
            <label class="dv-fl"><span>设备名称</span><input v-model="syncForm.deviceName" placeholder="请输入设备名称" /></label>
            <label class="dv-fl"><span>主机地址</span><input v-model="syncForm.host" placeholder="请输入主机地址" /></label>
            <label class="dv-fl"
              ><span>端口号</span><input type="number" v-model.number="syncForm.port" placeholder="8080"
            /></label>
          </div>
          <div class="dv-mdl-f">
            <button class="dv-btn dv-btn-gh" @click="syncVisible = false">取消</button>
            <button class="dv-btn dv-btn-gold" :disabled="syncSaving" @click="handleSyncSubmit">
              {{ syncSaving ? "同步中…" : "提交" }}
            </button>
          </div>
        </div>
      </div>
    </Teleport>

    <Transition name="dv-ttf">
      <div v-if="addResult" class="dv-tt">
        <div class="dv-tt-i">
          <svg
            width="16"
            height="16"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            stroke-width="2.5"
            stroke-linecap="round"
          >
            <path d="M20 6L9 17l-5-5" />
          </svg>
        </div>
        <div class="dv-tt-b">
          <span class="dv-tt-t">添加成功</span
          ><span class="dv-tt-d">设备ID: {{ addResult.deviceId }} · 任务ID: {{ addResult.taskId }}</span>
        </div>
        <button class="dv-tt-x" @click="addResult = null">
          <svg
            width="14"
            height="14"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            stroke-width="2"
            stroke-linecap="round"
          >
            <path d="M18 6L6 18M6 6l12 12" />
          </svg>
        </button>
      </div>
    </Transition>
  </div>
</template>

<script setup lang="ts" name="deviceManage">
import { ref, reactive, computed, onMounted } from "vue";
import { ElMessage } from "element-plus";
import {
  addDeviceApi,
  syncDeviceConfigApi,
  createTaskApi,
  getDeviceListApi,
  getDriveListApi,
  getMagazineListApi,
  getDiscListApi,
  getRobotListApi
} from "@/api/modules/system";
import type { System } from "@/api/interface";

const loading = ref(false);
const dialogVisible = ref(false);
const syncVisible = ref(false);
const saving = ref(false);
const syncSaving = ref(false);
const addResult = ref<System.Device.AddResult | null>(null);
const activeId = ref<string | null>(null);
const selDr = ref<string[]>([]);
const openMags = ref(new Set<string>());
const secs = reactive<Record<string, boolean>>({ magazines: true, drives: false, robots: false });
const devices = ref<any[]>([]);
const drives = ref<any[]>([]);
const magazines = ref<any[]>([]);
const discs = ref<any[]>([]);
const robots = ref<any[]>([]);
const allChk = computed(() => drives.value.length > 0 && selDr.value.length === drives.value.length);
const indet = computed(() => selDr.value.length > 0 && !allChk.value);
const activeDev = computed(() => devices.value.find((d: any) => d.id === activeId.value));
const maxM = computed(() =>
  Math.max(devices.value.length, drives.value.length, magazines.value.length, discs.value.length, robots.value.length, 1)
);
const metrics = computed(() => [
  { val: devices.value.length, label: "设备", pct: (devices.value.length / maxM.value) * 100 },
  { val: drives.value.length, label: "光驱", pct: (drives.value.length / maxM.value) * 100 },
  { val: magazines.value.length, label: "盘匣", pct: (magazines.value.length / maxM.value) * 100 },
  { val: discs.value.length, label: "光盘", pct: (discs.value.length / maxM.value) * 100 },
  { val: robots.value.length, label: "机械手", pct: (robots.value.length / maxM.value) * 100 }
]);
const form = reactive<System.Device.AddRequest>({ deviceName: "", host: "", port: 8080 });
const syncForm = reactive<System.Device.SyncRequest>({ deviceCode: "", deviceName: "", host: "", port: 8080 });

async function fetchDevices() {
  loading.value = true;
  try {
    const res: any = await getDeviceListApi();
    devices.value = Array.isArray(res) ? res : res.data || [];
    if (devices.value.length && !activeId.value) selectDevice(devices.value[0].id);
  } finally {
    loading.value = false;
  }
}
async function selectDevice(id: string) {
  activeId.value = id;
  selDr.value = [];
  loading.value = true;
  try {
    const [dr, mr, di, ro] = await Promise.all([
      getDriveListApi(id),
      getMagazineListApi(id),
      getDiscListApi(id),
      getRobotListApi(id)
    ]);
    drives.value = Array.isArray(dr) ? dr : dr.data || [];
    magazines.value = Array.isArray(mr) ? mr : mr.data || [];
    discs.value = Array.isArray(di) ? di : di.data || [];
    robots.value = Array.isArray(ro) ? ro : ro.data || [];
  } finally {
    loading.value = false;
  }
}
function toggleSec(k: string) {
  secs[k] = !secs[k];
}
function toggleDr(id: string) {
  const i = selDr.value.indexOf(id);
  i >= 0 ? selDr.value.splice(i, 1) : selDr.value.push(id);
}
function chkAll(v: boolean) {
  selDr.value = v ? drives.value.map((d: any) => d.id) : [];
}
function toggleMag(id: string) {
  const s = new Set(openMags.value);
  s.has(id) ? s.delete(id) : s.add(id);
  openMags.value = s;
}
function discsByMagazine(magId: string) {
  return discs.value.filter((d: any) => d.magazineId === magId);
}
async function handleCreateTask(t: string) {
  if (!activeId.value) return;
  try {
    await createTaskApi({ deviceId: activeId.value, taskType: t });
    ElMessage.success(`${t} 任务已创建`);
  } catch {}
}
function handleAdd() {
  form.deviceName = "";
  form.host = "";
  form.port = 8080;
  dialogVisible.value = true;
}
function handleSync() {
  syncForm.deviceCode = "";
  syncForm.deviceName = "";
  syncForm.host = "";
  syncForm.port = 8080;
  syncVisible.value = true;
}
async function handleSubmit() {
  saving.value = true;
  try {
    const res: any = await addDeviceApi(form);
    addResult.value = res.data as System.Device.AddResult;
    dialogVisible.value = false;
    ElMessage.success("设备添加成功");
    fetchDevices();
  } catch {
  } finally {
    saving.value = false;
  }
}
async function handleSyncSubmit() {
  syncSaving.value = true;
  try {
    await syncDeviceConfigApi(syncForm);
    ElMessage.success("配置同步成功");
    syncVisible.value = false;
    fetchDevices();
  } catch {
  } finally {
    syncSaving.value = false;
  }
}
onMounted(() => {
  fetchDevices();
});
</script>

<style scoped>
@import url("https://fonts.googleapis.com/css2?family=Instrument+Sans:wght@400;500;600;700&family=JetBrains+Mono:wght@400;500;600&display=swap");

.dv {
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
  --c-ros: #c9506a;
  --c-rs2: rgba(201, 80, 106, 0.12);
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
.dv::before {
  content: "";
  position: fixed;
  inset: 0;
  background:
    radial-gradient(ellipse 70% 50% at 50% -5%, rgba(201, 168, 76, 0.04) 0%, transparent 70%),
    repeating-linear-gradient(0deg, transparent, transparent 1px, rgba(255, 255, 255, 0.006) 1px, rgba(255, 255, 255, 0.006) 2px);
  pointer-events: none;
  z-index: 0;
}
.dv > * {
  position: relative;
  z-index: 1;
}

.dv-hdr {
  background: var(--c-s);
  border: 1px solid var(--c-b);
  border-radius: var(--rad);
  padding: 18px 22px 14px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.dv-hdr-t {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
}
.dv-hdr-l {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.dv-hdr-title {
  font-size: 19px;
  font-weight: 700;
  letter-spacing: -0.3px;
  margin: 0;
  line-height: 1.2;
}
.dv-hdr-sub {
  font-size: 11px;
  color: var(--c-t3);
  font-weight: 500;
  letter-spacing: 0.4px;
  text-transform: uppercase;
  margin: 0;
}
.dv-hdr-r {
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
.dv-btn-gold {
  background: var(--c-gold);
  color: #0a0908;
  border-color: var(--c-gold);
}
.dv-btn-gold:hover {
  background: #dbb956;
  border-color: #dbb956;
  box-shadow: 0 2px 12px var(--c-gg);
}
.dv-btn-gh {
  background: transparent;
  border-color: transparent;
  color: var(--c-t2);
}
.dv-btn-gh:hover {
  background: var(--c-m);
  color: var(--c-t);
}
.dv-btn-xs {
  padding: 4px 9px;
  font-size: 11px;
  border-radius: var(--rad-xs);
}
.dv-btn-gld {
  background: var(--c-gs);
  color: var(--c-gold);
  border-color: transparent;
}
.dv-btn-gld:hover {
  background: rgba(201, 168, 76, 0.2);
}
.dv-btn-amb {
  background: var(--c-as);
  color: var(--c-amb);
  border-color: transparent;
}
.dv-btn-amb:hover {
  background: rgba(217, 153, 42, 0.2);
}
.dv-btn-ros {
  background: var(--c-rs2);
  color: var(--c-ros);
  border-color: transparent;
}
.dv-btn-ros:hover {
  background: rgba(201, 80, 106, 0.2);
}

.dv-mtrs {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 7px;
}
.dv-mtr {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 9px 13px;
  background: var(--c-bg);
  border-radius: var(--rad-s);
  position: relative;
  overflow: hidden;
}
.dv-mtr-v {
  font-family: "JetBrains Mono", monospace;
  font-size: 21px;
  font-weight: 600;
  color: var(--c-gold);
  line-height: 1.2;
}
.dv-mtr-l {
  font-size: 10px;
  font-weight: 600;
  color: var(--c-t3);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}
.dv-mtr-tr {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  height: 2px;
  background: rgba(255, 255, 255, 0.04);
}
.dv-mtr-f {
  height: 100%;
  background: linear-gradient(90deg, var(--c-gold), transparent);
  transition: width 0.5s ease;
}

.dv-rack {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.dv-rack-label {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 10px;
  font-weight: 600;
  color: var(--c-t3);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}
.dv-rack-c {
  background: var(--c-m);
  padding: 1px 6px;
  border-radius: 100px;
  font-family: "JetBrains Mono", monospace;
  font-size: 9px;
}
.dv-rack-b {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}
.dv-blade {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 16px 8px 12px;
  border: 1px solid var(--c-b);
  border-radius: var(--rad-s);
  background: var(--c-bg);
  cursor: pointer;
  transition: all 0.15s;
  font-family: inherit;
  outline: none;
  min-width: 0;
}
.dv-blade:hover {
  border-color: var(--c-b2);
  background: var(--c-s2);
}
.dv-blade.on {
  border-color: var(--c-gold);
  background: var(--c-gs);
  box-shadow: inset 0 0 0 1px rgba(201, 168, 76, 0.1);
}
.dv-blade-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  flex-shrink: 0;
}
.dv-blade-dot.idle {
  background: var(--c-amb);
}
.dv-blade-dot.running {
  background: var(--c-grn);
  box-shadow: 0 0 8px var(--c-grn);
}
.dv-blade-dot.fault {
  background: var(--c-rd);
  box-shadow: 0 0 8px var(--c-rd);
}
.dv-blade.on .dv-blade-dot.idle,
.dv-blade.on .dv-blade-dot.running,
.dv-blade.on .dv-blade-dot.fault {
  background: #0a0908;
  box-shadow: none;
}
.dv-blade-b {
  display: flex;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
}
.dv-blade-n {
  font-size: 13px;
  font-weight: 600;
}
.dv-blade-c {
  font-size: 10px;
  color: var(--c-t3);
  font-family: "JetBrains Mono", monospace;
}
.dv-blade.on .dv-blade-n {
  color: var(--c-gold);
}
.dv-rack-empty {
  color: var(--c-t3);
  font-size: 13px;
  font-weight: 500;
}

.dv-body {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.dv-sec {
  background: var(--c-s);
  border: 1px solid var(--c-b);
  border-radius: var(--rad);
  overflow: hidden;
}
.dv-sec-h {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 12px 18px;
  cursor: pointer;
  user-select: none;
  transition: background 0.12s;
}
.dv-sec-h:hover {
  background: var(--c-m);
}
.dv-sec-h > svg:nth-child(2) {
  color: var(--c-gold);
  opacity: 0.8;
  flex-shrink: 0;
}
.dv-sec-h > span:nth-child(3) {
  font-size: 13px;
  font-weight: 600;
}
.dv-ch {
  color: var(--c-t3);
  transition: transform 0.2s;
  flex-shrink: 0;
}
.dv-ch.on {
  transform: rotate(90deg);
}
.dv-ch.sm {
  color: var(--c-t3);
}
.dv-pill {
  font-size: 10px;
  font-weight: 600;
  background: var(--c-gs);
  color: var(--c-gold);
  padding: 1px 7px;
  border-radius: 100px;
  font-family: "JetBrains Mono", monospace;
}
.dv-sp {
  flex: 1;
}
.dv-acts {
  display: flex;
  align-items: center;
  gap: 5px;
}
.dv-tg {
  font-size: 11px;
  color: var(--c-t3);
  font-weight: 500;
}
.dv-sec-b {
  padding: 14px 18px 18px;
  border-top: 1px solid var(--c-b);
}
.dv-none {
  padding: 22px 14px;
  text-align: center;
  color: var(--c-t3);
  font-size: 13px;
  font-weight: 500;
}
.dv-none.cp {
  padding: 10px 6px;
}

.dv-info-g {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 9px;
}
.dv-info-c {
  display: flex;
  flex-direction: column;
  gap: 3px;
  padding: 9px 13px;
  background: var(--c-bg);
  border-radius: var(--rad-s);
}
.dv-info-l {
  font-size: 10px;
  font-weight: 600;
  color: var(--c-t3);
  text-transform: uppercase;
  letter-spacing: 0.4px;
}
.dv-info-v {
  font-size: 13px;
  font-weight: 600;
  color: var(--c-t);
}
.dv-info-v.mono {
  font-family: "JetBrains Mono", monospace;
  font-size: 12px;
  font-weight: 500;
}
.dv-badge {
  display: inline-flex;
  padding: 2px 9px;
  border-radius: 100px;
  font-size: 10px;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.4px;
  align-self: flex-start;
}
.dv-badge.idle {
  background: var(--c-as);
  color: var(--c-amb);
}
.dv-badge.running {
  background: var(--c-gs2);
  color: var(--c-grn);
}
.dv-badge.fault {
  background: var(--c-rs);
  color: var(--c-rd);
}

.dv-mag + .dv-mag {
  margin-top: 3px;
}
.dv-mag-h {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 7px;
  border-radius: var(--rad-s);
  cursor: pointer;
  transition: background 0.12s;
}
.dv-mag-h:hover {
  background: var(--c-m);
}
.dv-mag-pic {
  width: 36px;
  height: 27px;
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  background: var(--c-s2);
  border: 1px solid rgba(255, 255, 255, 0.06);
  color: var(--c-gold);
  opacity: 0.7;
}
.dv-mag-b {
  display: flex;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
}
.dv-mag-n {
  font-size: 13px;
  font-weight: 600;
}
.dv-mag-m {
  font-size: 11px;
  color: var(--c-t2);
}

.dv-ds {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
  padding: 5px 0 3px 20px;
}
.dv-d {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 6px 10px 6px 6px;
  border-radius: var(--rad-s);
  background: var(--c-bg);
  border: 1px solid var(--c-b);
  transition: all 0.15s;
}
.dv-d:hover {
  border-color: var(--c-b2);
}
.dv-d.rw {
  border-left: 3px solid var(--c-gold);
}
.dv-d-pic {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  background: var(--c-s2);
  color: var(--c-gold);
  opacity: 0.75;
}
.dv-d-b {
  display: flex;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
}
.dv-d-no {
  font-family: "JetBrains Mono", monospace;
  font-size: 11px;
  font-weight: 600;
}
.dv-d-ty {
  font-size: 10px;
  color: var(--c-t2);
}
.dv-d-bg {
  font-size: 8px;
  font-weight: 800;
  padding: 1px 5px;
  border-radius: 2px;
  letter-spacing: 0.3px;
  margin-left: auto;
}
.dv-d-bg.w {
  background: var(--c-gs);
  color: var(--c-gold);
}
.dv-d-bg.r {
  background: var(--c-m);
  color: var(--c-t3);
}

.dv-drv-g {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(165px, 1fr));
  gap: 10px;
}
.dv-drv {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 5px;
  padding: 12px 12px 12px;
  border-radius: var(--rad);
  border: 1px solid var(--c-b);
  background: var(--c-bg);
  cursor: pointer;
  transition: all 0.15s;
  position: relative;
}
.dv-drv:hover {
  border-color: var(--c-b2);
  background: var(--c-s2);
}
.dv-drv.sel {
  border-color: var(--c-gold);
  background: var(--c-gs);
}
.dv-drv-c {
  position: absolute;
  top: 9px;
  left: 9px;
}
.dv-drv-c input {
  accent-color: var(--c-gold);
}
.dv-drv-photo {
  width: 120px;
  height: 68px;
  border-radius: 5px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 2px 0 4px;
  background: var(--c-s2);
  border: 1px solid rgba(255, 255, 255, 0.05);
  color: var(--c-gold);
  opacity: 0.65;
}
.dv-drv-n {
  font-size: 13px;
  font-weight: 600;
  text-align: center;
}
.dv-drv-cd {
  font-size: 10px;
  font-family: "JetBrains Mono", monospace;
  color: var(--c-t2);
}
.dv-drv-st {
  font-size: 9px;
  font-weight: 700;
  padding: 1px 7px;
  border-radius: 100px;
  text-transform: uppercase;
  letter-spacing: 0.4px;
}
.dv-drv-st.idle {
  background: var(--c-as);
  color: var(--c-amb);
}
.dv-drv-st.running {
  background: var(--c-gs2);
  color: var(--c-grn);
}
.dv-drv-st.fault {
  background: var(--c-rs);
  color: var(--c-rd);
}
.dv-cb {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  color: var(--c-t2);
  cursor: pointer;
}
.dv-cb input {
  accent-color: var(--c-gold);
}
.dv-sn {
  font-size: 10px;
  font-weight: 600;
  color: var(--c-gold);
  font-family: "JetBrains Mono", monospace;
  background: var(--c-gs);
  padding: 1px 6px;
  border-radius: 100px;
}

.dv-rbt-g {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(155px, 1fr));
  gap: 10px;
}
.dv-rbt {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 5px;
  padding: 12px;
  border-radius: var(--rad);
  border: 1px solid var(--c-b);
  background: var(--c-bg);
  transition: all 0.15s;
}
.dv-rbt:hover {
  border-color: var(--c-b2);
  background: var(--c-s2);
}
.dv-rbt-photo {
  width: 80px;
  height: 60px;
  border-radius: 5px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 2px;
  background: var(--c-s2);
  border: 1px solid rgba(255, 255, 255, 0.05);
  color: var(--c-gold);
  opacity: 0.65;
}
.dv-rbt-led {
  width: 6px;
  height: 6px;
  border-radius: 50%;
}
.dv-rbt-led.idle {
  background: var(--c-amb);
}
.dv-rbt-led.running {
  background: var(--c-grn);
  box-shadow: 0 0 6px var(--c-grn);
}
.dv-rbt-led.fault {
  background: var(--c-rd);
  box-shadow: 0 0 6px var(--c-rd);
}
.dv-rbt-n {
  font-size: 13px;
  font-weight: 600;
  text-align: center;
}
.dv-rbt-c {
  font-size: 10px;
  font-family: "JetBrains Mono", monospace;
  color: var(--c-t2);
}
.dv-rbt-st {
  font-size: 9px;
  font-weight: 700;
  padding: 1px 7px;
  border-radius: 100px;
  text-transform: uppercase;
  letter-spacing: 0.4px;
}
.dv-rbt-st.idle {
  background: var(--c-as);
  color: var(--c-amb);
}
.dv-rbt-st.running {
  background: var(--c-gs2);
  color: var(--c-grn);
}
.dv-rbt-st.fault {
  background: var(--c-rs);
  color: var(--c-rd);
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
.dv-fl input {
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
.dv-fl input:focus {
  border-color: var(--c-gold);
  box-shadow: 0 0 0 3px var(--c-gs);
}
.dv-fl input::placeholder {
  color: var(--c-t3);
}

.dv-tt {
  position: fixed;
  bottom: 28px;
  right: 28px;
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 12px 16px;
  background: var(--c-s);
  border: 1px solid var(--c-grn);
  border-radius: var(--rad);
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.5);
  z-index: 2000;
  max-width: 380px;
}
.dv-tt-i {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: var(--c-gs2);
  color: var(--c-grn);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.dv-tt-b {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.dv-tt-t {
  font-size: 13px;
  font-weight: 700;
}
.dv-tt-d {
  font-size: 11px;
  color: var(--c-t2);
}
.dv-tt-x {
  margin-left: auto;
  border: none;
  background: none;
  color: var(--c-t3);
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  display: flex;
}
.dv-tt-x:hover {
  background: var(--c-m);
  color: var(--c-t);
}
.dv-ttf-enter-active,
.dv-ttf-leave-active {
  transition: all 0.25s ease;
}
.dv-ttf-enter-from,
.dv-ttf-leave-to {
  opacity: 0;
  transform: translateY(12px);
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
  .dv {
    padding: 18px 20px;
  }
  .dv-mtrs {
    grid-template-columns: repeat(3, 1fr);
  }
  .dv-info-g {
    grid-template-columns: repeat(2, 1fr);
  }
}
@media (max-width: 600px) {
  .dv {
    padding: 12px;
  }
  .dv-mtrs {
    grid-template-columns: repeat(2, 1fr);
  }
  .dv-info-g {
    grid-template-columns: 1fr;
  }
  .dv-drv-g {
    grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
  }
  .dv-rbt-g {
    grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
  }
  .dv-hdr-t {
    flex-direction: column;
    align-items: flex-start;
    gap: 10px;
  }
}
</style>
