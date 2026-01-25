package org.dxy.domain.model.vo;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/25 0:04
 */
public class ResourceId extends Identifier<Long> {

    protected ResourceId(Long value) {
        super(value);
    }
    
    public static ResourceId of(Long value) {
        return new ResourceId(value);
    }
}
