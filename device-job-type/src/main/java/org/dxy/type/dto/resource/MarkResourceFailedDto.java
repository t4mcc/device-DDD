package org.dxy.type.dto.resource;

import lombok.Data;

/**
 * @description 标记资源故障DTO
 * @author dxy
 * @createTime 2026/1/25 22:36
 */
@Data
public class MarkResourceFailedDto {
    private Long resourceId;
    private String failureReason;
}