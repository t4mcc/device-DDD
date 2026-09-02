package org.dxy.domain.model.vo.id;

import lombok.Getter;

@Getter
public class MoveId extends Identifier<Long> {

    private MoveId(Long value) {
        super(value);
    }

    public static MoveId of(Long value) {
        return new MoveId(value);
    }
}
