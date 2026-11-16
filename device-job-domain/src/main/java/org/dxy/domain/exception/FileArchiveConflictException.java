package org.dxy.domain.exception;

/** 已存在的文件标识对应不同内容，或并发写入发生唯一键冲突。 */
public class FileArchiveConflictException extends DomainException {

    public FileArchiveConflictException(String message) {
        super(message);
    }

    public FileArchiveConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}
