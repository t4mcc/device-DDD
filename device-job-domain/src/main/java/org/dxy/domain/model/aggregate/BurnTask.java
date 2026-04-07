package org.dxy.domain.model.aggregate;

import lombok.Getter;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.TaskStatus;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/16 22:32
 */
@Getter
public class BurnTask extends Aggregate {
    private TaskId taskId;
    private TaskStatus status;
//    private BurnStep step;
    private DiscId discId;
    private DriveId driveId;


    public static BurnTask create(
            TaskId taskId
    ){
        BurnTask burnTask  = new BurnTask();
        burnTask .taskId = taskId;
        burnTask.status = TaskStatus.INIT;
//        aggregate .step = BurnStep.INIT;
        return burnTask;
    }


    public void assignResources(DiscId discId, DriveId driveId) {
        this.discId = discId;
        this.driveId = driveId;
        this.status = TaskStatus.READY;
    }
}
