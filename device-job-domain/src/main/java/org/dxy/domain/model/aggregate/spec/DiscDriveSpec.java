package org.dxy.domain.model.aggregate.spec;

import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

public sealed interface DiscDriveSpec extends TaskSpec
        permits BurnSpec, ScanSpec, MigrateSpec, MoveSpec {

    DiscId discId();

    DriveId driveId();

    DiscDriveSpec assign(DiscId discId, DriveId driveId);
}
