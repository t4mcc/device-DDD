package org.dxy.cases.logicaldisc;

import org.dxy.type.dto.logicaldisc.LogicalDiscFileMessage;

/**
 * 外部文件入盘用例。
 */
public interface IngestLogicalDiscFileUseCase {

    void ingest(LogicalDiscFileMessage message);
}
