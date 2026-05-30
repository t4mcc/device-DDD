package org.dxy.domain.model.vo.id;

public class MagazineId extends Identifier<Long> {

    public MagazineId(Long value) {
        super(value);
    }

    public static MagazineId of(Long value) {
        return new MagazineId(value);
    }
}
