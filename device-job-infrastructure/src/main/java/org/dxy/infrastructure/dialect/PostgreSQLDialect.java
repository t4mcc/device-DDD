package org.dxy.infrastructure.dialect;

/**
 * PostgreSQL 方言实现
 */
public class PostgreSQLDialect implements DialectStrategy {

    @Override
    public String getDialectName() {
        return "PostgreSQL";
    }

    @Override
    public String buildUpsert(String table, String[] columns, String[] updateColumns) {
        StringBuilder sql = new StringBuilder();
        sql.append("INSERT INTO ").append(table).append(" (");
        sql.append(String.join(", ", columns));
        sql.append(") VALUES (");
        sql.append("?,".repeat(columns.length));
        sql.deleteCharAt(sql.length() - 1);
        sql.append(") ON CONFLICT DO UPDATE SET ");
        
        for (int i = 0; i < updateColumns.length; i++) {
            if (i > 0) sql.append(", ");
            sql.append(updateColumns[i]).append(" = EXCLUDED.").append(updateColumns[i]);
        }
        
        return sql.toString();
    }

    @Override
    public String concat(String... values) {
        return String.join(" || ", values);
    }

    @Override
    public String dateFormat(String dateExpr, String format) {
        return "TO_CHAR(" + dateExpr + ", '" + format + "')";
    }

    @Override
    public String jsonExtract(String jsonExpr, String path) {
        return jsonExpr + " ->> '" + path + "'";
    }

    @Override
    public String now() {
        return "NOW()";
    }

    @Override
    public String limit(long offset, long limit) {
        return "LIMIT " + limit + " OFFSET " + offset;
    }
}
