package org.dxy.infrastructure.dialect;

import com.zaxxer.hikari.HikariDataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

/**
 * SQL 方言工具类
 * 启动时自动识别数据库类型，后续直接使用
 */
@Slf4j
@Component
public class SqlDialectUtil implements InitializingBean, ApplicationContextAware {

    private static String dbType;
    private static ApplicationContext applicationContext;

    @Override
    public void setApplicationContext(ApplicationContext ctx) throws BeansException {
        applicationContext = ctx;
    }

    @Override
    public void afterPropertiesSet() {
        try {
            DataSource dataSource = applicationContext.getBean(DataSource.class);
            if (dataSource instanceof HikariDataSource hikariDataSource) {
                String jdbcUrl = hikariDataSource.getJdbcUrl();
                dbType = getDbTypeFromJdbcUrl(jdbcUrl);
                log.info("当前数据库类型: {}", dbType);
            }
        } catch (Exception e) {
            dbType = "MySQL";
            log.warn("无法识别数据库类型，默认使用 MySQL");
        }
    }

    /**
     * 生成 LIMIT 语句
     */
    public static String limit(long count) {
        return getDialect().limit(count);
    }

    /**
     * 生成 LIMIT offset, count 语句
     */
    public static String limit(long offset, long count) {
        return getDialect().limit(offset, count);
    }

    /**
     * 获取当前时间函数
     */
    public static String now() {
        return getDialect().now();
    }

    /**
     * 获取当前数据库方言
     */
    public static DialectStrategy getDialect() {
        return DialectFactory.getDialect(dbType);
    }

    /**
     * 从 JDBC URL 识别数据库类型
     */
    private static String getDbTypeFromJdbcUrl(String jdbcUrl) {
        if (jdbcUrl == null) return "MySQL";
        
        if (jdbcUrl.contains(":dm:"))        return "DM";
        if (jdbcUrl.contains(":postgresql:")) return "PostgreSQL";
        if (jdbcUrl.contains(":h2:"))        return "H2";
        return "MySQL";
    }
}
