package org.dxy.domain.model.vo;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/25 0:03
 */
public class TaskId extends Identifier<Long>{

    @JsonCreator
    public TaskId(@JsonProperty("value") Long value) {
        super(value);
    }
    
    public static TaskId of(Long value) {
        return new TaskId(value);
    }
}
