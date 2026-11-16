package org.dxy.cases.logicaldisc;

import org.dxy.domain.model.entity.FileBlock;
import org.dxy.domain.model.vo.BlockSize;
import org.dxy.domain.model.vo.id.FileBlockId;
import org.dxy.domain.model.vo.id.FileId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IngestLogicalDiscFileUseCaseImplTest {

    private static final FileId FILE_ID = FileId.builder().value(100L).build();
    private static final FileBlockId FIRST_ID = FileBlockId.builder().value(1L).build();
    private static final FileBlockId SECOND_ID = FileBlockId.builder().value(2L).build();

    @Test
    void 相同文件块集合不依赖顺序() {
        Map<FileBlockId, FileBlock> existing = Map.of(
                FIRST_ID, block(FIRST_ID, 10L, "first"),
                SECOND_ID, block(SECOND_ID, 20L, "second"));
        Map<FileBlockId, IngestLogicalDiscFileUseCaseImpl.ParsedBlock> incoming = Map.of(
                SECOND_ID, new IngestLogicalDiscFileUseCaseImpl.ParsedBlock(SECOND_ID, 20L, "second"),
                FIRST_ID, new IngestLogicalDiscFileUseCaseImpl.ParsedBlock(FIRST_ID, 10L, "first"));

        assertTrue(IngestLogicalDiscFileUseCaseImpl.sameBlockContent(existing, incoming));
    }

    @Test
    void 缺块或內容变化不视为相同() {
        Map<FileBlockId, FileBlock> existing = Map.of(
                FIRST_ID, block(FIRST_ID, 10L, "first"),
                SECOND_ID, block(SECOND_ID, 20L, "second"));

        assertFalse(IngestLogicalDiscFileUseCaseImpl.sameBlockContent(existing, Map.of(
                FIRST_ID, new IngestLogicalDiscFileUseCaseImpl.ParsedBlock(FIRST_ID, 10L, "first"))));
        assertFalse(IngestLogicalDiscFileUseCaseImpl.sameBlockContent(existing, Map.of(
                FIRST_ID, new IngestLogicalDiscFileUseCaseImpl.ParsedBlock(FIRST_ID, 11L, "first"),
                SECOND_ID, new IngestLogicalDiscFileUseCaseImpl.ParsedBlock(SECOND_ID, 20L, "second"))));
    }

    private FileBlock block(FileBlockId id, long size, String path) {
        return new FileBlock(id, null, FILE_ID, BlockSize.of(size), path);
    }
}
