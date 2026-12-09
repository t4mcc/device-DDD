package org.dxy.type.dto;

/**
 * 通用业务返回结果：承载用例的成功/失败与提示信息。
 * <p>由查询用例返回，HTTP 控制器再映射为 {@code R}；用例层不依赖 HTTP 结构。</p>
 *
 * @param data    业务数据
 * @param success 是否成功
 * @param msg     提示信息
 * @param <T>     业务数据类型
 */
public record CommonDto<T>(T data, boolean success, String msg) {

    /**
     * 带业务数据的成功结果。
     *
     * @param data 业务数据
     * @param msg  提示信息
     * @return 成功结果
     */
    public static <T> CommonDto<T> ok(T data, String msg) {
        return new CommonDto<>(data, true, msg);
    }

    /**
     * 失败结果。
     *
     * @param msg 失败原因
     * @return 失败结果
     */
    public static <T> CommonDto<T> fail(String msg) {
        return new CommonDto<>(null, false, msg);
    }
}
