package org.dxy.cases.logicaldisc;

import org.dxy.type.dto.logicaldisc.FileDto;

/**
 * 外部文件入盘用例。
 */
public interface IngestLogicalDiscFileUseCase {

    void ingest(FileDto message);
}
