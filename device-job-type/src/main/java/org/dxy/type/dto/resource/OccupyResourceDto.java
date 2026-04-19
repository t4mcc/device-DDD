package org.dxy.type.dto.resource;

import lombok.Data;

/**
 * @description 占用资源DTO
 * @author dxy
 * @createTime 2026/1/25 22:36
 */
@Data
public class OccupyResourceDto {
    private Long resourceId;
    private Long taskId;
}