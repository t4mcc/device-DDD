package org.dxy.infrastructure.dialect;

/**
 * 达梦（DM）数据库方言实现
 * 达梦不支持 LIMIT 关键字，使用 FETCH FIRST 实现分页
 */
public class DMDialect implements DialectStrategy {

    @Override
    public String getDialectName() {
        return "DM";
    }

    @Override
    public String buildUpsert(String table, String[] columns, String[] updateColumns) {
        StringBuilder sql = new StringBuilder();
        sql.append("MERGE INTO ").append(table).append(" USING DUAL ON (");
        sql.append(columns[0]).append(" = ?");
        sql.append(") WHEN MATCHED THEN UPDATE SET ");
        
        for (int i = 0; i < updateColumns.length; i++) {
            if (i > 0) sql.append(", ");
            sql.append(updateColumns[i]).append(" = ?");
        }
        
        sql.append(" WHEN NOT MATCHED THEN INSERT (");
        sql.append(String.join(", ", columns));
        sql.append(") VALUES (");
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
        return "TO_CHAR(" + dateExpr + ", '" + format + "')";
    }

    @Override
    public String jsonExtract(String jsonExpr, String path) {
        return jsonExpr + " ->> '" + path + "'";
    }

    @Override
    public String now() {
        return "SYSDATE";
    }

    /**
     * 达梦分页实现
     * 使用 FETCH FIRST 实现 LIMIT 功能
     */
    @Override
    public String limit(long offset, long limit) {
        if (offset == 0) {
            return "FETCH FIRST " + limit + " ROWS ONLY";
        }
        return "OFFSET " + offset + " ROWS FETCH NEXT " + limit + " ROWS ONLY";
    }
}
