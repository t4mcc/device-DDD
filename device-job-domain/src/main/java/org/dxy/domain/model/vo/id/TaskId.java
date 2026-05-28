package org.dxy.domain.model.vo.id;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/25 0:03
 */
public class TaskId extends Identifier<Long> {


    public TaskId(Long value) {
        super(value);
    }
    
    public static TaskId of(Long value) {
        return new TaskId(value);
    }
}
