package org.dxy.domain.model.vo.id;

import org.dxy.domain.model.vo.Identifier;

/**
 * @ description: 光驱ID值对象
 * @ author: dxy
 * @ createTime: 2026/2/27
 */
public class DriveId extends Identifier<Long> {

    public DriveId(Long value) {
        super(value);
    }

    public static DriveId of(Long value) {
        return new DriveId(value);
    }
}