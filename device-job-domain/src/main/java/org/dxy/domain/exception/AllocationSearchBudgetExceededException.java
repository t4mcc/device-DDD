package org.dxy.domain.exception;

/** 精确分配搜索达到计算预算，尚不能确认全局最优结果。 */
public class AllocationSearchBudgetExceededException extends DomainException {

    public AllocationSearchBudgetExceededException(String message) {
        super(message);
    }
}
