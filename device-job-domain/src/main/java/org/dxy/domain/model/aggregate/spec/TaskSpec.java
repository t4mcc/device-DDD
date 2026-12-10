package org.dxy.domain.model.aggregate.spec;

import org.dxy.domain.model.vo.TaskType;

public sealed interface TaskSpec
        permits DiscDriveSpec, MoveSpec, OpenMagazineSpec, CloseMagazineSpec, InitializeSlotSpec,
        PickDiscSpec, PlaceDiscSpec, EjectTraySpec, RetractTraySpec,
        RotateDrumSpec, HomeDrumSpec, MoveRobotArmSpec, HomeRobotArmSpec,
        ClearRobotFaultSpec, ClearDriveFaultSpec, CleanSpec {

    TaskType type();
}
