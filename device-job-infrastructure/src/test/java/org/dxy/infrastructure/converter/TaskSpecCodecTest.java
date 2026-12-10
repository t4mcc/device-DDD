package org.dxy.infrastructure.converter;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.dxy.domain.model.aggregate.spec.BurnSpec;
import org.dxy.domain.model.aggregate.spec.CleanSpec;
import org.dxy.domain.model.aggregate.spec.ClearDriveFaultSpec;
import org.dxy.domain.model.aggregate.spec.ClearRobotFaultSpec;
import org.dxy.domain.model.aggregate.spec.CloseMagazineSpec;
import org.dxy.domain.model.aggregate.spec.EjectTraySpec;
import org.dxy.domain.model.aggregate.spec.HomeDrumSpec;
import org.dxy.domain.model.aggregate.spec.HomeRobotArmSpec;
import org.dxy.domain.model.aggregate.spec.MigrateSpec;
import org.dxy.domain.model.aggregate.spec.MoveRobotArmSpec;
import org.dxy.domain.model.aggregate.spec.MoveSpec;
import org.dxy.domain.model.aggregate.spec.MoveTarget;
import org.dxy.domain.model.aggregate.spec.OpenMagazineSpec;
import org.dxy.domain.model.aggregate.spec.PickDiscSpec;
import org.dxy.domain.model.aggregate.spec.PlaceDiscSpec;
import org.dxy.domain.model.aggregate.spec.RetractTraySpec;
import org.dxy.domain.model.aggregate.spec.RotateDrumSpec;
import org.dxy.domain.model.aggregate.spec.ScanSpec;
import org.dxy.domain.model.aggregate.spec.TaskSpec;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.MigrateReturnMode;
import org.dxy.domain.model.vo.TaskType;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.type.vo.TaskSpecVO;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskSpecCodecTest {

    private final TaskSpecCodec codec = new TaskSpecCodec(new ObjectMapper());
    private final DiscId discId = DiscId.builder().value(1L).build();
    private final DriveId driveId = DriveId.builder().value(2L).build();
    private final MagazineId magazineId = MagazineId.builder().value(3L).build();
    private final LogicalDiscId logicalDiscId = LogicalDiscId.builder().value(4L).build();

    @Test
    void allSpecsRoundTrip() {
        List<TaskSpec> specs = List.of(
                new BurnSpec(discId, driveId, logicalDiscId),
                new ScanSpec(discId, driveId),
                new MigrateSpec(discId, driveId, logicalDiscId, MigrateReturnMode.KEEP_DISC),
                new MoveSpec(discId, driveId),
                new MoveSpec(discId, new MoveTarget.ToSlot(magazineId, 2)),
                new OpenMagazineSpec(magazineId),
                new CloseMagazineSpec(magazineId),
                new PickDiscSpec(discId),
                new PlaceDiscSpec(discId, driveId, new DiscPosition(1, 2, 3, 4)),
                new EjectTraySpec(driveId),
                new RetractTraySpec(driveId),
                new RotateDrumSpec(5),
                new HomeDrumSpec(),
                new MoveRobotArmSpec(6, 7),
                new HomeRobotArmSpec(),
                new ClearRobotFaultSpec(),
                new ClearDriveFaultSpec(driveId),
                new CleanSpec(List.of(FileId.builder().value(8L).build(), FileId.builder().value(9L).build()))
        );

        for (TaskSpec spec : specs) {
            TaskSpec restored = codec.decode(codec.encode(spec), spec.type());
            assertEquals(spec, restored, spec.type().name());
        }
    }

    @Test
    void placeDiscAllowsTargetWithoutDrive() {
        TaskSpec spec = new PlaceDiscSpec(discId, null, new DiscPosition(1, 2, 3, 4));

        TaskSpec restored = codec.decode(codec.encode(spec), TaskType.PLACE_DISC);

        assertEquals(spec, restored);
    }

    @Test
    void cleanAcceptsLegacyCommaString() {
        TaskSpec restored = codec.decode("{\"type\":\"CLEAN\",\"fileIds\":\"8,9\"}", TaskType.CLEAN);

        assertEquals(new CleanSpec(List.of(
                FileId.builder().value(8L).build(),
                FileId.builder().value(9L).build())), restored);
    }

    @Test
    void viewExposesTypeAndFlatParams() {
        TaskSpecVO view = codec.toView(codec.encode(new BurnSpec(discId, driveId, logicalDiscId)),
                TaskType.BURN.name());

        assertEquals("BURN", view.type());
        assertEquals(1, view.params().get("discId"));
        assertEquals(2, view.params().get("driveId"));
        assertEquals(4, view.params().get("logicalDiscId"));
    }

    @Test
    void emptySpecProducesEmptyView() {
        TaskSpecVO view = codec.toView(null, TaskType.HOME_DRUM.name());

        assertEquals("HOME_DRUM", view.type());
        assertTrue(view.params().isEmpty());
    }
}
