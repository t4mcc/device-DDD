package org.dxy.domain.model.aggregate;

import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.SlotId;
import org.dxy.type.constant.RobotStatus;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/12 21:05
 */
public class RobotAggregate {
    private RobotId robotId;
    private RobotStatus status;

    public void moveDisc(SlotId slotId, DriveId driveId) {

        if(status != RobotStatus.IDLE){
            throw new IllegalArgumentException("robot busy");
        }

        status = RobotStatus.BUSY;

        //发送设备命令
    }

}
