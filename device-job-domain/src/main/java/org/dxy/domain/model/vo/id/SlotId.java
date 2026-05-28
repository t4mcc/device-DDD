package org.dxy.domain.model.vo.id;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/12 21:21
 */
public class SlotId extends Identifier<Long> {

    public SlotId(Long value) {
        super(value);
    }

    public static SlotId of(Long value) {
        return new SlotId(value);
    }
}
