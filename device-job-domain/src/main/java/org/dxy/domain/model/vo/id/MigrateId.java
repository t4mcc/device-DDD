package org.dxy.domain.model.vo.id;

import lombok.Getter;

@Getter
public class MigrateId extends Identifier<Long> {

    private MigrateId(Long value) {
        super(value);
    }

    public static MigrateId of(Long value) {
        return new MigrateId(value);
    }
}
