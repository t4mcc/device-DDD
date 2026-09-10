package org.dxy.infrastructure.common;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 自动填充处理器
 * 处理 createTime、updateTime、createUser、updateUser 字段
 */
@Slf4j
@Component
public class AutoFillHandler implements MetaObjectHandler {

    /**
     * 插入时自动填充
     */
    @Override
    public void insertFill(MetaObject metaObject) {
        log.debug("自动填充插入字段");
        LocalDateTime now = LocalDateTime.now();
        String currentUser = UserContext.getCurrentUser();

        // 填充 createTime
        this.strictInsertFill(metaObject, "createTime", LocalDateTime.class, now);
        // 填充 updateTime
        this.strictInsertFill(metaObject, "updateTime", LocalDateTime.class, now);
        // 填充 createUser
        this.strictInsertFill(metaObject, "createUser", String.class, currentUser);
        // 填充 updateUser
        this.strictInsertFill(metaObject, "updateUser", String.class, currentUser);
    }

    /**
     * 更新时自动填充
     */
    @Override
    public void updateFill(MetaObject metaObject) {
        log.debug("自动填充更新字段");
        this.strictUpdateFill(metaObject, "updateTime", LocalDateTime.class, LocalDateTime.now());
        this.strictUpdateFill(metaObject, "updateUser", String.class, UserContext.getCurrentUser());
    }
}
