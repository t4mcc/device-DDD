package org.dxy.domain.model.vo.id;

import lombok.Getter;

@Getter
public class BurnId extends Identifier<Long> {

    private BurnId(Long value) {
        super(value);
    }

    public static BurnId of(Long value) {
        return new BurnId(value);
    }
}
