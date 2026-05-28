import http from "@/api";
import qs from "qs";
import type { System } from "@/api/interface/index";

// ==================== 菜单管理 ====================

/** 获取菜单列表 */
export const getMenuListApi = (params?: System.Menu.Query) => {
  return http.post<System.Menu.ResMenu[]>(`/system/menu/list`, qs.stringify(params || {}));
};

/** 获取菜单树（用于上级菜单选择，Ztree 格式） */
export const getMenuTreeApi = () => {
  return http.get<System.Menu.TreeNode[]>(`/system/menu/menuTreeData`);
};

/** 获取角色菜单树（用于角色授权，带 checked 状态） */
export const getRoleMenuTreeApi = (roleId?: number) => {
  return http.get<System.Menu.TreeNode[]>(`/system/menu/roleMenuTreeData`, { roleId });
};

/** 新增菜单 */
export const addMenuApi = (params: System.Menu.Form) => {
  return http.post(`/system/menu/add`, qs.stringify(params));
};

/** 编辑菜单 */
export const editMenuApi = (params: System.Menu.Form) => {
  return http.post(`/system/menu/edit`, qs.stringify(params));
};

/** 删除菜单 */
export const deleteMenuApi = (menuId: number) => {
  return http.get(`/system/menu/remove/${menuId}`);
};

/** 校验菜单名称唯一 */
export const checkMenuNameUniqueApi = (params: { menuName: string; parentId?: number }) => {
  return http.post<boolean>(`/system/menu/checkMenuNameUnique`, qs.stringify(params));
};

// ==================== 角色管理 ====================

/** 获取角色列表（分页，RuoYi 格式: { code, msg, total, rows }） */
export const getRoleListApi = (params: System.Role.Query): Promise<System.Role.ResPage> => {
  return http.post(`/system/role/list`, qs.stringify(params)) as any;
};

/** 新增角色 */
export const addRoleApi = (params: System.Role.Form) => {
  return http.post(`/system/role/add`, qs.stringify(params));
};

/** 编辑角色 */
export const editRoleApi = (params: System.Role.Form) => {
  return http.post(`/system/role/edit`, qs.stringify(params));
};

/** 删除角色 */
export const deleteRoleApi = (ids: string) => {
  return http.post(`/system/role/remove`, qs.stringify({ ids }));
};

/** 校验角色名称唯一 */
export const checkRoleNameUniqueApi = (params: { roleName: string; roleId?: number }) => {
  return http.post<boolean>(`/system/role/checkRoleNameUnique`, qs.stringify(params));
};

/** 校验角色权限字符唯一 */
export const checkRoleKeyUniqueApi = (params: { roleKey: string; roleId?: number }) => {
  return http.post<boolean>(`/system/role/checkRoleKeyUnique`, qs.stringify(params));
};

/** 修改角色状态 */
export const changeRoleStatusApi = (params: { roleId: number; status: string }) => {
  return http.post(`/system/role/changeStatus`, qs.stringify(params));
};

/** 保存角色数据权限 */
export const authDataScopeApi = (params: { roleId: number; deptIds: string; dataScope: string }) => {
  return http.post(`/system/role/authDataScope`, qs.stringify(params));
};

/** 获取部门树 */
export const getDeptTreeApi = (roleId?: number) => {
  return http.get<System.Menu.TreeNode[]>(`/system/role/deptTreeData`, { roleId });
};

// ==================== 用户管理 ====================

/** 用户列表（分页） */
export const getUserListApi = (params: System.User.Query): Promise<System.User.ResPage> => {
  return http.post(`/system/user/list`, qs.stringify(params)) as any;
};

/** 新增用户 */
export const addUserApi = (params: System.User.Form) => {
  return http.post(`/system/user/add`, qs.stringify(params));
};

/** 编辑用户 */
export const editUserApi = (params: System.User.Form) => {
  return http.post(`/system/user/edit`, qs.stringify(params));
};

/** 删除用户 */
export const deleteUserApi = (ids: string) => {
  return http.post(`/system/user/remove`, qs.stringify({ ids }));
};

/** 重置密码 */
export const resetUserPwdApi = (params: { userId: number; loginName: string; password: string }) => {
  return http.post(`/system/user/resetPwd`, qs.stringify(params));
};

/** 修改用户状态 */
export const changeUserStatusApi = (params: { userId: number; status: string }) => {
  return http.post(`/system/user/changeStatus`, qs.stringify(params));
};

/** 用户部门树 */
export const getUserDeptTreeApi = () => {
  return http.get<System.Menu.TreeNode[]>(`/system/user/deptTreeData`);
};

/** 获取全部角色（分配角色用） */
export const getAllRoleListApi = (): Promise<System.User.ResPage> => {
  return http.post(`/system/role/list`, qs.stringify({ pageNum: 1, pageSize: 1000 })) as any;
};
