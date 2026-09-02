package org.dxy.domain.model.vo.id;

import lombok.Getter;

@Getter
public class ScanId extends Identifier<Long> {

    private ScanId(Long value) {
        super(value);
    }

    public static ScanId of(Long value) {
        return new ScanId(value);
    }
}
