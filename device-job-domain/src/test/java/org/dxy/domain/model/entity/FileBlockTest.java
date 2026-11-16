package org.dxy.domain.model.entity;

import org.dxy.domain.model.vo.BlockSize;
import org.dxy.domain.model.vo.id.FileBlockId;
import org.dxy.domain.model.vo.id.FileId;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

class FileBlockTest {

    @Test
    void 文件块不能超过8MB() {
        assertThrows(IllegalArgumentException.class, () -> new FileBlock(
                FileBlockId.builder().value(1L).build(),
                null,
                FileId.builder().value(1L).build(),
                BlockSize.of(8L * 1024 * 1024 + 1),
                "block-path"));
    }
}
