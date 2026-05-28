package org.dxy.domain.event.device;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.SlotId;

import java.util.List;

@Builder
public record DeviceRegisteredEvent(
        DeviceId deviceId,
        String deviceName,
        String host,
        Integer port,
        List<RobotId> robotIds,
        List<DriveId> driveIds,
        List<SlotId> slotIds
) implements DomainEvent {
}
