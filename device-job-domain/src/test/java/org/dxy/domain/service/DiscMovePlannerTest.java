package org.dxy.domain.service;

import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.RobotArm;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.DiscStatus;
import org.dxy.type.constant.DriveStatus;
import org.dxy.type.constant.RobotStatus;
import org.dxy.type.constant.TrayState;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 领域服务：移盘计划的跨聚合前置条件与步骤序列。
 */
class DiscMovePlannerTest {

    private static final TaskId TASK = TaskId.builder().value(100L).build();
    private static final DeviceId DEV = DeviceId.builder().value(1L).build();
    private static final RobotId ROBOT = RobotId.builder().value(1L).build();
    private static final DiscId DISC = DiscId.builder().value(10L).build();
    private static final DriveId DRIVE = DriveId.builder().value(20L).build();
    private static final MagazineId MAG = MagazineId.builder().value(1L).build();

    private final DiscMovePlanner planner = new DiscMovePlanner();

    @Test
    void loadBuildsOrderedPlanAndRotatesFirstWhenNotAligned() {
        DiscPosition source = DiscPosition.builder().column(1).layer(1).slot(1).discIndex(1).build();
        Disc disc = Disc.create(DISC, "DISC-10", source);
        Magazine magazine = magazineContaining(source, DISC);
        RobotArm robot = RobotArm.create(ROBOT);
        Drive drive = Drive.create(DRIVE, 1L);
        Device device = device(); // currentColumn = 0

        MovePlan plan = planner.planLoad(disc, magazine, robot, drive, device);

        assertEquals(MovePlan.Kind.LOAD, plan.getKind());
        assertEquals(List.of(
                MoveStep.ROTATE_TO_SOURCE,
                MoveStep.OPEN_SOURCE,
                MoveStep.PICK_DISC,
                MoveStep.CLOSE_SOURCE,
                MoveStep.CARRY_TO_TARGET,
                MoveStep.EJECT_TRAY,
                MoveStep.PLACE_DISC,
                MoveStep.RETRACT_TRAY), plan.getSteps());
    }

    @Test
    void loadSkipsRotateWhenDrumAlreadyAligned() {
        DiscPosition source = DiscPosition.builder().column(1).layer(1).slot(1).discIndex(1).build();
        Disc disc = Disc.create(DISC, "DISC-10", source);
        RobotArm robot = RobotArm.create(ROBOT);
        Device device = device();
        device.rotateDrum(TASK, 1);
        device.pullEvents();

        MovePlan plan = planner.planLoad(disc, magazineContaining(source, DISC), robot,
                Drive.create(DRIVE, 1L), device);

        assertEquals(MoveStep.OPEN_SOURCE, plan.current());
        assertEquals(false, plan.getSteps().contains(MoveStep.ROTATE_TO_SOURCE));
    }

    @Test
    void loadRejectsWhenRobotAlreadyCarriesDisc() {
        DiscPosition source = DiscPosition.builder().column(1).layer(1).slot(1).discIndex(1).build();
        Disc disc = Disc.create(DISC, "DISC-10", source);
        RobotArm robot = RobotArm.load(ROBOT, RobotStatus.CARRYING, DISC, 100);

        assertThrows(IllegalStateException.class,
                () -> planner.planLoad(disc, magazineContaining(source, DISC), robot,
                        Drive.create(DRIVE, 1L), device()));
    }

    @Test
    void moveRejectsOccupiedTargetSlot() {
        DiscPosition source = DiscPosition.builder().column(1).layer(1).slot(1).discIndex(1).build();
        DiscPosition target = DiscPosition.builder().column(2).layer(1).slot(1).discIndex(2).build();
        Disc disc = Disc.create(DISC, "DISC-10", source);
        Magazine targetMagazine = Magazine.create(MAG, 2, 1, 1);
        targetMagazine.occupySlot(TASK, target.discIndex(), DiscId.builder().value(99L).build());

        assertThrows(IllegalStateException.class,
                () -> planner.planMove(disc, magazineContaining(source, DISC),
                        RobotArm.create(ROBOT), targetMagazine, device(), target));
    }

    @Test
    void moveBuildsPlanForSlotToSlot() {
        DiscPosition source = DiscPosition.builder().column(1).layer(1).slot(1).discIndex(1).build();
        DiscPosition target = DiscPosition.builder().column(2).layer(2).slot(1).discIndex(3).build();
        Disc disc = Disc.create(DISC, "DISC-10", source);

        MovePlan plan = planner.planMove(disc, magazineContaining(source, DISC),
                RobotArm.create(ROBOT), Magazine.create(MAG, 2, 2, 1), device(), target);

        assertEquals(MovePlan.Kind.MOVE, plan.getKind());
        assertEquals(List.of(
                MoveStep.ROTATE_TO_SOURCE,
                MoveStep.OPEN_SOURCE,
                MoveStep.PICK_DISC,
                MoveStep.CLOSE_SOURCE,
                MoveStep.CARRY_TO_TARGET,
                MoveStep.ROTATE_TO_TARGET,
                MoveStep.OPEN_TARGET,
                MoveStep.PLACE_DISC,
                MoveStep.CLOSE_TARGET), plan.getSteps());
    }

    @Test
    void returnBuildsPlanFromDriveToSlot() {
        DiscPosition home = DiscPosition.builder().column(2).layer(1).slot(1).discIndex(1).build();
        Disc disc = Disc.load(DISC, "DISC-10", home, DiscStatus.IN_DRIVE, null, DRIVE, 1L);
        Drive source = Drive.load(DRIVE, 1L, DriveStatus.BUSY, DISC, TrayState.EJECTED);

        MovePlan plan = planner.planReturn(disc, source, RobotArm.create(ROBOT),
                Magazine.create(MAG, 2, 1, 1), device(), home);

        assertEquals(MovePlan.Kind.RETURN, plan.getKind());
        assertEquals(List.of(
                MoveStep.EJECT_TRAY,
                MoveStep.PICK_DISC,
                MoveStep.RETRACT_TRAY,
                MoveStep.ROTATE_TO_TARGET,
                MoveStep.OPEN_TARGET,
                MoveStep.CARRY_TO_TARGET,
                MoveStep.PLACE_DISC,
                MoveStep.CLOSE_TARGET), plan.getSteps());
    }

    private Magazine magazineContaining(DiscPosition pos, DiscId discId) {
        Magazine magazine = Magazine.create(MAG, pos.column(), pos.layer(), pos.slot());
        magazine.occupySlot(TASK, pos.discIndex(), discId);
        magazine.pullEvents();
        return magazine;
    }

    private Device device() {
        return Device.register(DEV, "127.0.0.1", 9000, DeviceModel.CDL_600, null);
    }
}
