package org.dxy.domain.model.vo;

/**
 * 值对象：任务编码，用于对外展示。
 */
public record TaskCode(String value) {

    public TaskCode {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("任务编码不能为空");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
