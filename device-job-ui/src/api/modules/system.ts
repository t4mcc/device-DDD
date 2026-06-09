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

// ==================== 部门管理 ====================

/** 部门列表（树形） */
export const getDeptListApi = (params?: { deptName?: string; status?: string }) => {
  return http.post<System.Dept.ResDept[]>(`/system/dept/list`, qs.stringify(params || {}));
};

/** 部门树数据 */
export const getDeptTreeDataApi = (excludeId?: number) => {
  return http.get<System.Menu.TreeNode[]>(`/system/dept/treeData/${excludeId || 0}`);
};

/** 根据ID查部门 */
export const getDeptByIdApi = (deptId: number): Promise<System.Dept.ResDept> => {
  return http.post(`/system/dept/list`, qs.stringify({ deptId })) as any;
};

/** 新增部门 */
export const addDeptApi = (params: System.Dept.Form) => {
  return http.post(`/system/dept/add`, qs.stringify(params));
};

/** 编辑部门 */
export const editDeptApi = (params: System.Dept.Form) => {
  return http.post(`/system/dept/edit`, qs.stringify(params));
};

/** 删除部门 */
export const deleteDeptApi = (deptId: number) => {
  return http.get(`/system/dept/remove/${deptId}`);
};

// ==================== 岗位管理 ====================

export const getPostListApi = (params?: any): Promise<System.Post.ResPage> => {
  return http.post(`/system/post/list`, qs.stringify(params || {})) as any;
};
export const addPostApi = (params: any) => {
  return http.post(`/system/post/add`, qs.stringify(params));
};
export const editPostApi = (params: any) => {
  return http.post(`/system/post/edit`, qs.stringify(params));
};
export const deletePostApi = (ids: string) => {
  return http.post(`/system/post/remove`, qs.stringify({ ids }));
};

// ==================== 字典管理 ====================

export const getDictTypeListApi = (params?: any): Promise<System.Dict.ResPage> => {
  return http.post(`/system/dict/list`, qs.stringify(params || {})) as any;
};
export const addDictTypeApi = (params: any) => {
  return http.post(`/system/dict/add`, qs.stringify(params));
};
export const editDictTypeApi = (params: any) => {
  return http.post(`/system/dict/edit`, qs.stringify(params));
};
export const deleteDictTypeApi = (ids: string) => {
  return http.post(`/system/dict/remove`, qs.stringify({ ids }));
};
export const getDictDataListApi = (params?: any): Promise<System.Dict.ResDataPage> => {
  return http.post(`/system/dict/data/list`, qs.stringify(params || {})) as any;
};
export const addDictDataApi = (params: any) => {
  return http.post(`/system/dict/data/add`, qs.stringify(params));
};
export const editDictDataApi = (params: any) => {
  return http.post(`/system/dict/data/edit`, qs.stringify(params));
};
export const deleteDictDataApi = (ids: string) => {
  return http.post(`/system/dict/data/remove`, qs.stringify({ ids }));
};

// ==================== 参数配置 ====================

export const getConfigListApi = (params?: any): Promise<System.Config.ResPage> => {
  return http.post(`/system/config/list`, qs.stringify(params || {})) as any;
};
export const addConfigApi = (params: any) => {
  return http.post(`/system/config/add`, qs.stringify(params));
};
export const editConfigApi = (params: any) => {
  return http.post(`/system/config/edit`, qs.stringify(params));
};
export const deleteConfigApi = (ids: string) => {
  return http.post(`/system/config/remove`, qs.stringify({ ids }));
};

// ==================== 通知公告 ====================

export const getNoticeListApi = (params?: any): Promise<System.Notice.ResPage> => {
  return http.post(`/system/notice/list`, qs.stringify(params || {})) as any;
};
export const addNoticeApi = (params: any) => {
  return http.post(`/system/notice/add`, qs.stringify(params));
};
export const editNoticeApi = (params: any) => {
  return http.post(`/system/notice/edit`, qs.stringify(params));
};
export const deleteNoticeApi = (ids: string) => {
  return http.post(`/system/notice/remove`, qs.stringify({ ids }));
};

// ==================== 设备管理 ====================

/** 添加设备（JSON body，走 8081 端口） */
export const addDeviceApi = (params: System.Device.AddRequest) => {
  return http.post(`/api/device/devices`, params, { baseURL: "" } as any);
};

/** 同步设备配置（JSON body，走 8081 端口） */
export const syncDeviceConfigApi = (params: System.Device.SyncRequest) => {
  return http.post(`/api/device/devices/sync-config`, params, { baseURL: "" } as any);
};

/** 创建任务（刻录/回迁/清理） */
export const createTaskApi = (params: System.Device.CreateTaskRequest) => {
  return http.post(`/api/device/devices/tasks`, params, { baseURL: "" } as any);
};

/** 设备列表 */
export const getDeviceListApi = (): Promise<any> => {
  return http.get(`/api/device/devices`, undefined, { baseURL: "" } as any) as any;
};

/** 获取设备下的光驱 */
export const getDriveListApi = (deviceId: number | string): Promise<any> => {
  return http.get(`/api/device/devices/${deviceId}/drives`, undefined, { baseURL: "" } as any) as any;
};

/** 获取设备下的盘匣 */
export const getMagazineListApi = (deviceId: number | string): Promise<any> => {
  return http.get(`/api/device/devices/${deviceId}/magazines`, undefined, { baseURL: "" } as any) as any;
};

/** 获取设备下的光盘 */
export const getDiscListApi = (deviceId: number | string): Promise<any> => {
  return http.get(`/api/device/devices/${deviceId}/discs`, undefined, { baseURL: "" } as any) as any;
};

/** 获取设备下的机械手 */
export const getRobotListApi = (deviceId: number | string): Promise<any> => {
  return http.get(`/api/device/devices/${deviceId}/robots`, undefined, { baseURL: "" } as any) as any;
};

// ==================== 任务管理 ====================

/** 任务列表 */
export const getTaskListApi = (params?: System.Task.ResTask): Promise<any> => {
  return http.get(`/api/device/tasks`, params, { baseURL: "" } as any) as any;
};

/** 按状态筛选任务 */
export const getTaskListByStatusApi = (status: string): Promise<any> => {
  return http.get(`/api/device/tasks`, { status }, { baseURL: "" } as any) as any;
};

/** 按类型筛选任务 */
export const getTaskListByTypeApi = (taskType: string): Promise<any> => {
  return http.get(`/api/device/tasks`, { taskType }, { baseURL: "" } as any) as any;
};

/** 任务详情 */
export const getTaskDetailApi = (id: number): Promise<any> => {
  return http.get(`/api/device/tasks/${id}`, undefined, { baseURL: "" } as any) as any;
};

/** 创建任务 */
export const createTaskForDeviceApi = (params: System.Device.CreateTaskRequest) => {
  return http.post(`/api/device/tasks`, params, { baseURL: "" } as any);
};

// ==================== 任务组读模型 ====================

/** 根节点列表（任务组） */
export const getTaskGroupListApi = (): Promise<System.TaskGroup.ResTaskReadNode[]> => {
  return http.get(`/api/device/task-groups`, undefined, { baseURL: "" } as any) as any;
};

/** 按状态筛选根节点 */
export const getTaskGroupListByStatusApi = (status: string): Promise<System.TaskGroup.ResTaskReadNode[]> => {
  return http.get(`/api/device/task-groups`, { status }, { baseURL: "" } as any) as any;
};

/** 按类型筛选根节点 */
export const getTaskGroupListByTypeApi = (taskType: string): Promise<System.TaskGroup.ResTaskReadNode[]> => {
  return http.get(`/api/device/task-groups`, { taskType }, { baseURL: "" } as any) as any;
};

/** 节点详情 */
export const getTaskGroupDetailApi = (id: number): Promise<System.TaskGroup.ResTaskReadNode> => {
  return http.get(`/api/device/task-groups/${id}`, undefined, { baseURL: "" } as any) as any;
};

/** 子节点列表（展开用） */
export const getTaskGroupChildrenApi = (groupId: number): Promise<System.TaskGroup.ResTaskReadNode[]> => {
  return http.get(`/api/device/task-groups/${groupId}/children`, undefined, { baseURL: "" } as any) as any;
};

// ==================== 操作日志 ====================

export const getOperlogListApi = (params?: any): Promise<System.Log.ResPage> => {
  return http.post(`/monitor/operlog/list`, qs.stringify(params || {})) as any;
};
export const deleteOperlogApi = (ids: string) => {
  return http.post(`/monitor/operlog/remove`, qs.stringify({ ids }));
};
export const cleanOperlogApi = () => {
  return http.post(`/monitor/operlog/clean`);
};

// ==================== 登录日志 ====================

export const getLogininforListApi = (params?: any): Promise<System.Log.ResLoginPage> => {
  return http.post(`/monitor/logininfor/list`, qs.stringify(params || {})) as any;
};
export const deleteLogininforApi = (ids: string) => {
  return http.post(`/monitor/logininfor/remove`, qs.stringify({ ids }));
};
export const cleanLogininforApi = () => {
  return http.post(`/monitor/logininfor/clean`);
};
export const unlockAccountApi = (loginName: string) => {
  return http.post(`/monitor/logininfor/unlock`, qs.stringify({ loginName }));
};
