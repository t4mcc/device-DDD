package org.dxy.infrastructure.common;

import java.lang.annotation.*;

/**
 * 自动填充注解
 * 标记需要自动填充的字段
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AutoFill {

    /**
     * 填充策略
     */
    FillStrategy value() default FillStrategy.INSERT_UPDATE;

    /**
     * 填充策略枚举
     */
    enum FillStrategy {
        /**
         * 仅插入时填充
         */
        INSERT,

        /**
         * 仅更新时填充
         */
        UPDATE,

        /**
         * 插入和更新时都填充
         */
        INSERT_UPDATE
    }
}
