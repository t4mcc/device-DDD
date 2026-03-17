package org.dxy.domain.service;

import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

public interface RobotControlService {

    void fetchDisc(DiscId discId);

    void loadDisc(DriveId driveId);

    void returnDisc(DiscId discId);
}
