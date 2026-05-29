import { defineStore } from "pinia";
import { AuthState } from "@/stores/interface";
import { getAuthMenuListApi } from "@/api/modules/login";
import { getFlatMenuList, getShowMenuList, getAllBreadcrumbList } from "@/utils";
import type { System } from "@/api/interface";

export const useAuthStore = defineStore({
  id: "geeker-auth",
  state: (): AuthState => ({
    authButtonList: {},
    authMenuList: [],
    routeName: ""
  }),
  getters: {
    authButtonListGet: state => state.authButtonList,
    authMenuListGet: state => state.authMenuList,
    showMenuListGet: state => getShowMenuList(state.authMenuList),
    flatMenuListGet: state => getFlatMenuList(state.authMenuList),
    breadcrumbListGet: state => getAllBreadcrumbList(state.authMenuList)
  },
  actions: {
    async getAuthButtonList() {
      this.authButtonList = {};
    },
    async getAuthMenuList() {
      const res = await getAuthMenuListApi();
      const menus = (Array.isArray(res) ? res : (res as any).data || []) as System.Menu.ResMenu[];
      this.authMenuList = buildMenus(menus);
    },
    async setRouteName(name: string) {
      this.routeName = name;
    }
  }
});

// 后端 url → 前端组件路径
const VIEW_MAP: Record<string, string> = {
  "/system/role": "/system/roleManage/index",
  "/system/menu": "/system/menuMange/index",
  "/system/user": "/system/accountManage/index",
  "/system/dept": "/system/departmentManage/index",
  "/system/post": "/system/postManage/index",
  "/system/dict": "/system/dictManage/index",
  "/system/config": "/system/configManage/index",
  "/system/notice": "/system/noticeManage/index",
  "/devices": "/device/deviceManage/index",
  "/monitor/job": "/system/timingTask/index",
  "/monitor/operlog": "/system/systemLog/index",
  "/monitor/logininfor": "/system/systemLog/index"
};

// 全屏页面（不包裹 sidebar/header）
const FULL_SCREEN_SET = new Set(["/dataScreen"]);

function viewPath(url: string): string {
  if (!url || url === "#") return "";
  return VIEW_MAP[url] || "/" + url.replace(/^\//, "") + "/index";
}

/** 将 RuoYi 扁平菜单列表构建为前端 MenuOptions 树 */
function buildMenus(flat: System.Menu.ResMenu[], pid = 0): Menu.MenuOptions[] {
  return flat
    .filter(m => m.parentId === pid && m.menuType !== "F")
    .sort((a, b) => Number(a.orderNum) - Number(b.orderNum))
    .map(m => {
      const children = buildMenus(flat, m.menuId);
      const path = m.url && m.url !== "#" ? m.url : firstPath(children) || `/_m_${m.menuId}`;
      const item: Menu.MenuOptions = {
        path,
        name: path.replace(/[\/\-]/g, "_").replace(/^_/, "") || `m_${m.menuId}`,
        component: m.menuType === "C" ? viewPath(m.url || "") : undefined,
        meta: {
          icon: m.icon || "",
          title: m.menuName || "-",
          isHide: m.visible === "1",
          isFull: FULL_SCREEN_SET.has(m.url || ""),
          isAffix: false,
          isKeepAlive: false
        }
      };
      if (children.length) {
        item.children = children;
        if (m.menuType === "M") item.redirect = children[0].path;
      }
      return item;
    });
}

function firstPath(children: Menu.MenuOptions[]): string {
  for (const c of children) {
    const deep = c.children?.length ? firstPath(c.children) : "";
    if (deep) return deep;
    if (c.path) return c.path;
  }
  return "";
}
