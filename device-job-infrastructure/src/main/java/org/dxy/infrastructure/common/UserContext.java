package org.dxy.infrastructure.common;

import com.baomidou.mybatisplus.core.toolkit.StringUtils;

/**
 * 用户上下文
 * 获取当前登录用户信息
 */
public class UserContext {

    private static final ThreadLocal<String> CURRENT_USER = new ThreadLocal<>();

    /**
     * 设置当前用户
     */
    public static void setCurrentUser(String username) {
        CURRENT_USER.set(username);
    }

    /**
     * 获取当前用户
     */
    public static String getCurrentUser() {
        String user = CURRENT_USER.get();
        if (StringUtils.isBlank(user)) {
            return "system";
        }
        return user;
    }

    /**
     * 清除当前用户
     */
    public static void clear() {
        CURRENT_USER.remove();
    }
}
