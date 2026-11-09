package org.dxy.domain.exception;

/**
 * 领域业务规则异常基类。
 * <p>用于表达“参数本身合法，但当前业务规则不允许”的拒绝，例如状态迁移非法、容量不足、
 * 配置已冻结、资源不可用或跨聚合约束不满足。</p>
 * <p>参数校验错误应使用 {@link IllegalArgumentException}；技术或编程错误才使用
 * {@link IllegalStateException}。</p>
 */
public class DomainException extends RuntimeException {

    public DomainException(String message) {
        super(message);
    }

    public DomainException(String message, Throwable cause) {
        super(message, cause);
    }
}
