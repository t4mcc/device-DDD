package org.dxy.domain.model.vo.id;

import lombok.Getter;

@Getter
public class PolicyId extends Identifier<Long> {

    private PolicyId(Long value) {
        super(value);
    }

    public static PolicyId of(Long value) {
        return new PolicyId(value);
    }
}
