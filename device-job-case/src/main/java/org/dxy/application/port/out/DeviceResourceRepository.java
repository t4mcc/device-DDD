package org.dxy.application.port.out;

import org.dxy.type.po.DevicePO;
import org.dxy.type.po.DiscPO;
import org.dxy.type.po.DrivePO;
import org.dxy.type.po.MagazinePO;
import org.dxy.type.po.RobotPO;

public interface DeviceResourceRepository {

    UpsertResult upsertDevice(DevicePO device);

    UpsertResult upsertDrive(DrivePO drive);

    UpsertResult upsertMagazine(MagazinePO magazine);

    UpsertResult upsertDisc(DiscPO disc);

    UpsertResult upsertRobot(RobotPO robot);

    record UpsertResult(boolean created, Long resourceId) {}
}
