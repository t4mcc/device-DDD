package org.dxy.domain.model.vo.id;

import lombok.Getter;

@Getter
public class ProcessId extends Identifier<Long> {

    private ProcessId(Long value) {
        super(value);
    }

    public static ProcessId of(Long value) {
        return new ProcessId(value);
    }
}
