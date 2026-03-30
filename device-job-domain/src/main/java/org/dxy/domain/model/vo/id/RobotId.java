package org.dxy.domain.model.vo.id;

/**
 * @ description: 机械手ID值对象
 * @ author: dxy
 * @ createTime: 2026/3/17
 */
public record RobotId(Long value) {
    
    public RobotId {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException("RobotId不能为空或小于等于0");
        }
    }
    
    public static RobotId of(Long value) {
        return new RobotId(value);
    }
}