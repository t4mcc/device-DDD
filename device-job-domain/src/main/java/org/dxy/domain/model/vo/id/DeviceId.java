package org.dxy.domain.model.vo.id;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/31 12:22
 */

public class DeviceId extends Identifier<Long> {
    public DeviceId(Long value) {
        super(value);
    }

    public static DeviceId of(Long value) {
        return new DeviceId(value);
    }
}


