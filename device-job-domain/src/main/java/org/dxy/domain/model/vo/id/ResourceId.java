package org.dxy.domain.model.vo.id;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.dxy.domain.model.vo.Identifier;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/25 0:04
 */
public class ResourceId extends Identifier<Long> {

    @JsonCreator
    public ResourceId(@JsonProperty("value") Long value) {
        super(value);
    }
    
    public static ResourceId of(Long value) {
        return new ResourceId(value);
    }
}
