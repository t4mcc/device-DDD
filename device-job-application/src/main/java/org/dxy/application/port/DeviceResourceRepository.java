package org.dxy.application.port;

import org.dxy.type.po.ResourcePO;

public interface DeviceResourceRepository {
    UpsertResult upsertByDeviceTypeAndCode(ResourcePO resource);

    record UpsertResult(boolean created, Long resourceId) {
    }
}
