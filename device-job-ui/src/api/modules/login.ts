import { Login } from "@/api/interface/index";
import { PORT1 } from "@/api/config/servicePort";
import http from "@/api";
import qs from "qs";

/**
 * @name 登录模块
 */

// 用户登录 (RuoYi: POST /login, form data)
export const loginApi = (params: Login.ReqLoginForm) => {
  return http.post(PORT1 + `/login`, qs.stringify(params), { loading: false });
};

// 获取菜单列表 (对接 RuoYi /system/menu/list)
export const getAuthMenuListApi = () => {
  return http.post(`/system/menu/list`, qs.stringify({}), { loading: false });
};

// 获取按钮权限
export const getAuthButtonListApi = () => {
  return http.get<Login.ResAuthButtons>(PORT1 + `/auth/buttons`, {}, { loading: false });
};

// 用户退出登录 (RuoYi: /logout, 由 Shiro LogoutFilter 处理)
export const logoutApi = () => {
  return http.get(PORT1 + `/logout`);
};
