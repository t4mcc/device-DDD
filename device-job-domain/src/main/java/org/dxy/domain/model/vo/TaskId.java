package org.dxy.domain.model.vo;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/25 0:03
 */
public class TaskId extends Identifier<Long>{

    protected TaskId(Long value) {
        super(value);
    }
    
    public static TaskId of(Long value) {
        return new TaskId(value);
    }
}
