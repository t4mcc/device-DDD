package org.dxy.type.vo;

import lombok.Data;
import lombok.experimental.SuperBuilder;
import org.dxy.type.po.TaskReadPO;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/6/10 0:02
 */
@Data
@SuperBuilder
public class TaskReadVo extends TaskReadPO {
    private String discName;
    private String driveName;
}
