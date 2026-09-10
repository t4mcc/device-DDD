package org.dxy.infrastructure.dialect;

/**
 * H2 方言实现
 */
public class H2Dialect implements DialectStrategy {

    @Override
    public String getDialectName() {
        return "H2";
    }

    @Override
    public String buildUpsert(String table, String[] columns, String[] updateColumns) {
        // H2 支持 MERGE INTO 语法
        StringBuilder sql = new StringBuilder();
        sql.append("MERGE INTO ").append(table).append(" (");
        sql.append(String.join(", ", columns));
        sql.append(") KEY (").append(columns[0]).append(") VALUES (");
        sql.append("?,".repeat(columns.length));
        sql.deleteCharAt(sql.length() - 1);
        sql.append(")");
        
        return sql.toString();
    }

    @Override
    public String concat(String... values) {
        return "CONCAT(" + String.join(", ", values) + ")";
    }

    @Override
    public String dateFormat(String dateExpr, String format) {
        // H2 的日期格式化
        return "FORMATDATETIME(" + dateExpr + ", '" + format + "')";
    }

    @Override
    public String jsonExtract(String jsonExpr, String path) {
        // H2 不直接支持 JSON，这里简单处理
        return jsonExpr;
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
