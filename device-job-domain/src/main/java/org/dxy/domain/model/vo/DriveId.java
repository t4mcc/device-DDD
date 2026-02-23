package org.dxy.domain.model.vo;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/2/23 11:15
 */
public class DriveId extends Identifier<Long>{

    public DriveId(Long value) {
        super(value);
    }

    public static DriveId of(Long value) {
        return new DriveId(value);
    }
}
