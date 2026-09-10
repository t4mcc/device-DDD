package org.dxy.infrastructure.dialect;

/**
 * SQL 方言策略接口
 * 用于处理不同数据库的 SQL 差异
 */
public interface DialectStrategy {

    /**
     * 获取方言名称
     */
    String getDialectName();

    /**
     * 生成 upsert SQL
     * @param table 表名
     * @param columns 列名
     * @param updateColumns 需要更新的列名
     * @return upsert SQL
     */
    String buildUpsert(String table, String[] columns, String[] updateColumns);

    /**
     * 字符串连接函数
     * @param values 需要连接的值
     * @return 连接后的表达式
     */
    String concat(String... values);

    /**
     * 日期格式化函数
     * @param dateExpr 日期表达式
     * @param format 格式
     * @return 格式化后的表达式
     */
    String dateFormat(String dateExpr, String format);

    /**
     * JSON 字段提取
     * @param jsonExpr JSON 表达式
     * @param path 路径
     * @return 提取后的表达式
     */
    String jsonExtract(String jsonExpr, String path);

    /**
     * 获取当前时间函数
     * @return 当前时间表达式
     */
    String now();

    /**
     * 获取 LIMIT 语句
     * @param offset 偏移量
     * @param limit 限制数量
     * @return LIMIT 语句
     */
    String limit(long offset, long limit);

    /**
     * 获取 LIMIT count 语句（无偏移）
     * @param count 限制数量
     * @return LIMIT 语句
     */
    default String limit(long count) {
        return limit(0, count);
    }
}
