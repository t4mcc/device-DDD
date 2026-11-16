package org.dxy.domain.exception;

/** 逻辑盘容量不足或单个文件块超过逻辑盘容量。 */
public class AllocationCapacityException extends DomainException {

    public AllocationCapacityException(String message) {
        super(message);
    }
}
