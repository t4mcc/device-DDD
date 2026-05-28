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
}
