package org.dxy.infrastructure.dialect;

/**
 * MySQL 方言实现
 */
public class MySQLDialect implements DialectStrategy {

    @Override
    public String getDialectName() {
        return "MySQL";
    }

    @Override
    public String buildUpsert(String table, String[] columns, String[] updateColumns) {
        StringBuilder sql = new StringBuilder();
        sql.append("INSERT INTO ").append(table).append(" (");
        sql.append(String.join(", ", columns));
        sql.append(") VALUES (");
        sql.append("?,".repeat(columns.length));
        sql.deleteCharAt(sql.length() - 1);
        sql.append(") ON DUPLICATE KEY UPDATE ");
        
        for (int i = 0; i < updateColumns.length; i++) {
            if (i > 0) sql.append(", ");
            sql.append(updateColumns[i]).append(" = VALUES(").append(updateColumns[i]).append(")");
        }
        
        return sql.toString();
    }

    @Override
    public String concat(String... values) {
        return "CONCAT(" + String.join(", ", values) + ")";
    }

    @Override
    public String dateFormat(String dateExpr, String format) {
        return "DATE_FORMAT(" + dateExpr + ", '" + format + "')";
    }

    @Override
    public String jsonExtract(String jsonExpr, String path) {
        return "JSON_EXTRACT(" + jsonExpr + ", '" + path + "')";
    }

    @Override
    public String now() {
        return "NOW()";
    }

    @Override
    public String limit(long offset, long limit) {
        return "LIMIT " + offset + ", " + limit;
    }
}
