package org.dxy.cases.logicaldisc;

/**
 * 文件消息不可处理或逻辑盘规则冲突；MQ 适配器应拒绝且不重新入队。
 */
public class LogicalDiscValidationException extends RuntimeException {

    public LogicalDiscValidationException(String message) {
        super(message);
    }

    public LogicalDiscValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
