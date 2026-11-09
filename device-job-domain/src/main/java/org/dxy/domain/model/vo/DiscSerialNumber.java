package org.dxy.domain.model.vo;

/**
 * 值对象：底层设备分配的光盘序列号。
 * <p>与系统登记的业务编码 {@code discCode} 不同，该序列号由刻录设备在刻录后返回。</p>
 */
public record DiscSerialNumber(String value) {

    public DiscSerialNumber {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("光盘序列号不能为空");
        }
        value = value.trim();
    }
}
