package org.dxy.cases.support;

import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/**
 * 应用层事务边界：硬件调用在事务外，聚合持久化在事务内。
 */
@Component
public class TransactionRunner {

    private final TransactionTemplate transactionTemplate;

    public TransactionRunner(PlatformTransactionManager transactionManager) {
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public void run(Runnable action) {
        transactionTemplate.executeWithoutResult(status -> action.run());
    }

    public <T> T run(Supplier<T> action) {
        return transactionTemplate.execute(status -> action.get());
    }
}
