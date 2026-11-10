package org.dxy.domain.model.vo;

import lombok.Builder;

import java.util.regex.Pattern;

/**
 * 值对象：存储桶名称。
 * <p>遵循 S3 / JuiceFS 桶名格式约束：3-63 个字符，仅小写字母、数字、连字符和点，
 * 必须以字母或数字开头和结尾，不能包含连续点、`-.` 或 `.-`，不能是 IP 地址形式。</p>
 * <p>全局唯一性无法由单个值对象保证，由应用层预检查和数据库唯一索引共同保证。</p>
 */
@Builder
public record BucketName(String value) {

    private static final Pattern ALLOWED_CHARS = Pattern.compile("^[a-z0-9.-]+$");
    private static final Pattern IPV4 = Pattern.compile(
            "^(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)"
                    + "(\\.(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)){3}$");

    public BucketName {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("桶名不能为空");
        }
        if (value.length() < 3 || value.length() > 63) {
            throw new IllegalArgumentException("桶名长度必须在 3 到 63 个字符之间: " + value);
        }
        if (!ALLOWED_CHARS.matcher(value).matches()) {
            throw new IllegalArgumentException("桶名只能包含小写字母、数字、连字符和点: " + value);
        }
        if (!isLetterOrDigit(value.charAt(0)) || !isLetterOrDigit(value.charAt(value.length() - 1))) {
            throw new IllegalArgumentException("桶名必须以字母或数字开头和结尾: " + value);
        }
        if (value.contains("..")) {
            throw new IllegalArgumentException("桶名不能包含连续的点: " + value);
        }
        if (value.contains("-.") || value.contains(".-")) {
            throw new IllegalArgumentException("桶名不能包含 '-.' 或 '.-': " + value);
        }
        if (IPV4.matcher(value).matches()) {
            throw new IllegalArgumentException("桶名不能采用 IP 地址形式: " + value);
        }
    }

    /** 从外部输入创建桶名，去除首尾空白后校验。 */
    public static BucketName of(String value) {
        return BucketName.builder()
                .value(value == null ? null : value.trim())
                .build();
    }

    private static boolean isLetterOrDigit(char c) {
        return (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9');
    }
}
