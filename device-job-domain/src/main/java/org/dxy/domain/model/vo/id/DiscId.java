package org.dxy.domain.model.vo.id;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/2/23 11:15
 */
public class DiscId extends Identifier<Long> {

    public DiscId(Long value) {
        super(value);
    }

    public static DiscId of(Long value) {
        return new DiscId(value);
    }

}
