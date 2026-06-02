// 请求响应参数（不包含data）
export interface Result {
  code: string;
  msg: string;
}

// 请求响应参数（包含data）
export interface ResultData<T = any> extends Result {
  data: T;
}

// 分页响应参数
export interface ResPage<T> {
  list: T[];
  pageNum: number;
  pageSize: number;
  total: number;
}

// 分页请求参数
export interface ReqPage {
  pageNum: number;
  pageSize: number;
}

// 文件上传模块
export namespace Upload {
  export interface ResFileUrl {
    fileUrl: string;
  }
}

// 登录模块
export namespace Login {
  export interface ReqLoginForm {
    username: string;
    password: string;
    rememberMe?: boolean;
    validateCode?: string;
  }
  export interface ResLogin {
    access_token: string;
  }
  export interface ResAuthButtons {
    [key: string]: string[];
  }
}

export namespace User {
  export interface Query extends ReqPage {
    loginName?: string;
    status?: string;
    deptId?: number;
  }
  export interface ResUser {
    userId: number;
    loginName: string;
    userName: string;
    email: string;
    phonenumber: string;
    sex: string;
    avatar: string;
    status: string;
    delFlag: string;
    deptId: number;
    deptName?: string;
    createBy: string;
    createTime: string;
    updateBy: string;
    updateTime: string;
    remark: string;
    roles?: ResRoleItem[];
    roleIds?: number[];
  }
  export interface ResRoleItem {
    roleId: number;
    roleName: string;
    roleKey: string;
    status: string;
  }
  export interface ResPage {
    code: number;
    msg: string;
    total: number;
    rows: ResUser[];
  }
  export interface Form {
    userId?: number;
    loginName: string;
    userName: string;
    password?: string;
    email?: string;
    phonenumber?: string;
    sex?: string;
    status?: string;
    deptId?: number;
    roleIds?: string;
    postIds?: string;
    remark?: string;
  }
}

// 系统管理模块
export namespace System {
  export namespace Menu {
    export interface Query {
      menuName?: string;
      visible?: string;
    }
    export interface ResMenu {
      menuId: number;
      menuName: string;
      parentId: number;
      parentName: string;
      orderNum: string;
      url: string;
      target: string;
      menuType: string;
      visible: string;
      isRefresh: string;
      perms: string;
      icon: string;
      createBy: string;
      createTime: string;
      updateBy: string;
      updateTime: string;
      remark: string;
      children?: ResMenu[];
    }
    export interface Form {
      menuId?: number;
      menuName: string;
      parentId: number;
      parentName?: string;
      orderNum: string;
      url?: string;
      target?: string;
      menuType: string;
      visible?: string;
      isRefresh?: string;
      perms?: string;
      icon?: string;
      remark?: string;
    }
    export interface TreeNode {
      id: number;
      pId: number;
      name: string;
      title: string;
      checked: boolean;
      open: boolean;
      nocheck: boolean;
    }
  }
  export namespace Role {
    export interface Query extends ReqPage {
      roleName?: string;
      roleKey?: string;
      status?: string;
    }
    export interface ResRole {
      roleId: number;
      roleName: string;
      roleKey: string;
      roleSort: string;
      dataScope: string;
      status: string;
      delFlag: string;
      createBy: string;
      createTime: string;
      updateBy: string;
      updateTime: string;
      remark: string;
      menuIds?: number[];
      deptIds?: number[];
      flag: boolean;
    }
    export interface ResPage {
      code: number;
      msg: string;
      total: number;
      rows: ResRole[];
    }
    export interface Form {
      roleId?: number;
      roleName: string;
      roleKey: string;
      roleSort: string;
      status?: string;
      menuIds?: string;
      dataScope?: string;
      deptIds?: string;
      remark?: string;
    }
  }
  export namespace Dept {
    export interface ResDept {
      deptId: number;
      parentId: number;
      parentName: string;
      ancestors: string;
      deptName: string;
      orderNum: number;
      leader: string;
      phone: string;
      email: string;
      status: string;
      delFlag: string;
      createBy: string;
      createTime: string;
      updateBy: string;
      updateTime: string;
      remark: string;
      children?: ResDept[];
    }
    export interface Form {
      deptId?: number;
      parentId: number;
      deptName: string;
      orderNum: number;
      leader?: string;
      phone?: string;
      email?: string;
      status?: string;
      remark?: string;
    }
  }
  export namespace Post {
    export interface ResPost {
      postId: number;
      postCode: string;
      postName: string;
      postSort: string;
      status: string;
      createBy: string;
      createTime: string;
      remark: string;
    }
    export interface ResPage {
      code: number;
      msg: string;
      total: number;
      rows: ResPost[];
    }
  }
  export namespace Dict {
    export interface ResType {
      dictId: number;
      dictName: string;
      dictType: string;
      status: string;
      createBy: string;
      createTime: string;
      remark: string;
    }
    export interface ResPage {
      code: number;
      msg: string;
      total: number;
      rows: ResType[];
    }
    export interface ResData {
      dictCode: number;
      dictSort: number;
      dictLabel: string;
      dictValue: string;
      dictType: string;
      cssClass: string;
      listClass: string;
      isDefault: string;
      status: string;
      createTime: string;
      remark: string;
    }
    export interface ResDataPage {
      code: number;
      msg: string;
      total: number;
      rows: ResData[];
    }
  }
  export namespace Config {
    export interface ResConfig {
      configId: number;
      configName: string;
      configKey: string;
      configValue: string;
      configType: string;
      createBy: string;
      createTime: string;
      remark: string;
    }
    export interface ResPage {
      code: number;
      msg: string;
      total: number;
      rows: ResConfig[];
    }
  }
  export namespace Notice {
    export interface ResNotice {
      noticeId: number;
      noticeTitle: string;
      noticeType: string;
      noticeContent: string;
      status: string;
      createBy: string;
      createTime: string;
      remark: string;
    }
    export interface ResPage {
      code: number;
      msg: string;
      total: number;
      rows: ResNotice[];
    }
  }
  export namespace Device {
    export interface AddRequest {
      deviceName: string;
      host: string;
      port: number;
    }
    export interface AddResult {
      taskId: number;
      deviceId: number;
      deviceCode: string;
      deviceName: string;
      robotIds?: number[];
      driveIds?: number[];
      magazineIds?: number[];
      discIds?: number[];
      syncResult?: SyncResult;
    }
    export interface SyncRequest {
      deviceCode: string;
      deviceName: string;
      host: string;
      port: number;
    }
    export interface SyncResult {
      deviceCode: string;
      driveCount: number;
      magazineCount: number;
      slotCount: number;
      robotCount: number;
      createdCount: number;
      updatedCount: number;
      statusCounts: Record<string, number>;
    }
    export interface CreateTaskRequest {
      deviceId: number | string;
      taskType: string;
    }
    export interface CreateTaskResult {
      taskId: number;
      taskType: string;
      status: string;
    }
  }
  export namespace Task {
    export interface ResTask {
      id: number;
      taskName: string;
      taskDescription: string;
      taskType: string;
      status: string;
      step: string;
      stepStatus: string;
      deviceId: number;
      discId: number;
      driveId: number;
      assignedResourceId: number;
      result: string;
      errorMessage: string;
      errorCode: string;
      retryCount: number;
      maxRetryCount: number;
      createBy: string;
      createTime: string;
      updateBy: string;
      updateTime: string;
    }
  }

  export namespace TaskGroup {
    export interface ResTaskReadNode {
      id: number;
      taskGroupId: number;
      parentId: number | null;
      taskName: string;
      taskType: string;
      stepCode: string;
      status: string;
      errorMessage: string;
      deviceId: number;
      discId: number | null;
      driveId: number | null;
      level: number;
      sortOrder: number;
      createTime: string;
      updateTime: string;
    }
  }

  export namespace Log {
    export interface ResOperlog {
      operId: number;
      title: string;
      businessType: number;
      operName: string;
      deptName: string;
      operUrl: string;
      operIp: string;
      operLocation: string;
      operParam: string;
      jsonResult: string;
      status: number;
      errorMsg: string;
      operTime: string;
      costTime: number;
    }
    export interface ResPage {
      code: number;
      msg: string;
      total: number;
      rows: ResOperlog[];
    }
    export interface ResLogininfor {
      infoId: number;
      loginName: string;
      status: string;
      ipaddr: string;
      loginLocation: string;
      browser: string;
      os: string;
      msg: string;
      loginTime: string;
    }
    export interface ResLoginPage {
      code: number;
      msg: string;
      total: number;
      rows: ResLogininfor[];
    }
  }
}
