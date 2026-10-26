package org.dxy.domain.model.aggregate.spec;

import org.dxy.type.constant.TaskType;

public sealed interface TaskSpec
        permits DiscDriveSpec, OpenMagazineSpec, CloseMagazineSpec,
        PickDiscSpec, PlaceDiscSpec, EjectTraySpec, RetractTraySpec {

    TaskType type();
}
