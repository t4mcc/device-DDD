package org.dxy.application.port;

import org.dxy.type.po.DevicePO;
import org.dxy.type.po.DrivePO;
import org.dxy.type.po.MagazinePO;

public interface DeviceResourceRepository {

    UpsertResult upsertDevice(DevicePO device);

    UpsertResult upsertDrive(DrivePO drive);

    UpsertResult upsertMagazine(MagazinePO magazine);

    record UpsertResult(boolean created, Long resourceId) {}
}
