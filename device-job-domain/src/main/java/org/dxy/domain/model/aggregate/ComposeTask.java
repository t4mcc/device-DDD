package org.dxy.domain.model.aggregate;

import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

import org.dxy.type.constant.TaskType;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/4/26 9:50
 */
public class ComposeTask extends Aggregate {
    private TaskId taskId;
    private DriveId driveId;
    private DiscId discId;
    private TaskType taskType;
    private String errorCode;
    private String errorReason;




}
