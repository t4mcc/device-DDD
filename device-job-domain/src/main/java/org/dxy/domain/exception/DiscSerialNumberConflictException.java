package org.dxy.domain.exception;

/**
 * 光盘序列号冲突：同一序列号已绑定到其他光盘，或当前光盘试图改绑/清空序列号。
 */
public class DiscSerialNumberConflictException extends RuntimeException {

    public DiscSerialNumberConflictException(String message) {
        super(message);
    }

    public DiscSerialNumberConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}
