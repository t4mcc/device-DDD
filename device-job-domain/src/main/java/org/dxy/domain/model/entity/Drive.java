package org.dxy.domain.model.entity;

import lombok.Getter;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DriveId;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/2/8 11:43
 */

@Getter
public class Drive {
    private DriveId driveId;


    public void assignTo(TaskId taskId) {
    }



}
