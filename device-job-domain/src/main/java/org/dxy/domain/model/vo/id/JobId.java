package org.dxy.domain.model.vo.id;

import lombok.Getter;

@Getter
public class JobId extends Identifier<Long> {

    private JobId(Long value) {
        super(value);
    }

    public static JobId of(Long value) {
        return new JobId(value);
    }
}
