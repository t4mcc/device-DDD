package org.dxy.domain.model.aggregate;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.SlotId;
import org.dxy.type.constant.DiscStatus;
import org.dxy.type.constant.LocationType;

/**
 * @ description: 光盘聚合根
 * @ author: dxy
 * @ createTime: 2026/3/12 20:58
 */
@Getter
@AllArgsConstructor
public class Disc {

    /** 光盘唯一标识 */
    private DiscId discId;
    private DiscStatus status;
    private TaskId taskId;
  

    public void release() {
        if (this.status == DiscStatus.AVAILABLE) {
            return; // 已经是空闲，无需处理
        }

        this.status = DiscStatus.AVAILABLE;
        this.taskId = null;
    }

    public void allocateToTask(TaskId taskId) {

    }

    public void moveIn(DriveId driveId) {
    }
}
