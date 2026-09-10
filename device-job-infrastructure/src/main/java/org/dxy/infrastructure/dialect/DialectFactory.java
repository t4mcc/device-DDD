package org.dxy.infrastructure.dialect;

import java.util.HashMap;
import java.util.Map;

/**
 * 方言工厂
 * 根据数据库类型获取对应的方言实现
 */
public class DialectFactory {

    private static final Map<String, DialectStrategy> DIALECT_MAP = new HashMap<>();

    static {
        DIALECT_MAP.put("MySQL", new MySQLDialect());
        DIALECT_MAP.put("PostgreSQL", new PostgreSQLDialect());
        DIALECT_MAP.put("H2", new H2Dialect());
        DIALECT_MAP.put("DM", new DMDialect());
    }

    /**
     * 根据数据库类型获取方言
     * @param dbType 数据库类型
     * @return 方言策略
     */
    public static DialectStrategy getDialect(String dbType) {
        DialectStrategy dialect = DIALECT_MAP.get(dbType);
        if (dialect == null) {
            throw new IllegalArgumentException("Unsupported database type: " + dbType);
        }
        return dialect;
    }

    /**
     * 根据 JDBC URL 获取方言
     * @param jdbcUrl JDBC URL
     * @return 方言策略
     */
    public static DialectStrategy getDialectByJdbcUrl(String jdbcUrl) {
        if (jdbcUrl == null) {
            throw new IllegalArgumentException("JDBC URL cannot be null");
        }
        
        if (jdbcUrl.contains(":mysql:") || jdbcUrl.contains(":mariadb:")) {
            return DIALECT_MAP.get("MySQL");
        } else if (jdbcUrl.contains(":postgresql:")) {
            return DIALECT_MAP.get("PostgreSQL");
        } else if (jdbcUrl.contains(":h2:")) {
            return DIALECT_MAP.get("H2");
        } else if (jdbcUrl.contains(":dm:")) {
            return DIALECT_MAP.get("DM");
        }
        
        throw new IllegalArgumentException("Unsupported JDBC URL: " + jdbcUrl);
    }
}
