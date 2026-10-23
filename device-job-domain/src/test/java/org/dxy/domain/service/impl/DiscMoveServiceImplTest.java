package org.dxy.domain.service.impl;

import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.service.DiscMoveContext;
import org.dxy.domain.service.DiscMovePlanner;
import org.dxy.domain.service.DiscMoveResult;
import org.dxy.domain.service.MovePlan;
import org.dxy.domain.service.MoveStep;
import org.dxy.type.constant.LocationType;
import org.dxy.type.dto.DeviceResult;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DiscMoveServiceImplTest {

    private static final TaskId TASK = TaskId.builder().value(100L).build();
    private static final DeviceId DEVICE = DeviceId.builder().value(1L).build();
    private static final MagazineId SOURCE_MAG = MagazineId.builder().value(10L).build();
    private static final MagazineId TARGET_MAG = MagazineId.builder().value(20L).build();
    private static final DriveId DRIVE = DriveId.builder().value(30L).build();
    private static final DiscId DISC = DiscId.builder().value(40L).build();
    private static final DiscPosition SOURCE = DiscPosition.builder()
            .column(2).layer(3).slot(4).discIndex(5).build();
    private static final DiscPosition TARGET = DiscPosition.builder()
            .column(6).layer(7).slot(8).discIndex(9).build();

    private final Device device = mock(Device.class);
    private final Magazine source = mock(Magazine.class);
    private final Magazine target = mock(Magazine.class);
    private final Drive drive = mock(Drive.class);
    private final Disc disc = mock(Disc.class);
    private final DeviceExecution execution = mock(DeviceExecution.class);
    private final DiscMovePlanner planner = mock(DiscMovePlanner.class);
    private final DiscRepository discRepository = mock(DiscRepository.class);
    private final DeviceRepository deviceRepository = mock(DeviceRepository.class);
    private final MagazineRepository magazineRepository = mock(MagazineRepository.class);
    private final DriveRepository driveRepository = mock(DriveRepository.class);
    private final DiscMoveServiceImpl service = new DiscMoveServiceImpl(
            planner, discRepository, deviceRepository, magazineRepository, driveRepository, execution);

    DiscMoveServiceImplTest() {
        when(device.getDeviceId()).thenReturn(DEVICE);
        when(source.getMagazineId()).thenReturn(SOURCE_MAG);
        when(target.getMagazineId()).thenReturn(TARGET_MAG);
        when(drive.getDriveId()).thenReturn(DRIVE);
        when(disc.getDiscId()).thenReturn(DISC);
        when(device.pullEvents()).thenReturn(List.of());
    }

    @Test
    void moveExecutesAtomicStepsInOrder() {
        allOk();
        MovePlan plan = MovePlan.of(MovePlan.Kind.LOAD, SOURCE, null, DRIVE, List.of(
                MoveStep.ROTATE_TO_SOURCE, MoveStep.OPEN_SOURCE, MoveStep.PICK_DISC,
                MoveStep.CLOSE_SOURCE, MoveStep.CARRY_TO_TARGET, MoveStep.EJECT_TRAY,
                MoveStep.PLACE_DISC, MoveStep.RETRACT_TRAY));

        DiscMoveResult result = service.executeMove(plan, context(), execution);

        assertTrue(result.success());
        assertNull(result.failedStep());
        assertEquals(8, result.completedSteps().size());
        InOrder order = inOrder(execution);
        order.verify(execution).rotateDrum(DEVICE, SOURCE.column());
        order.verify(execution).openMagazine(SOURCE_MAG);
        order.verify(execution).pickDisc(DEVICE, DISC, SOURCE);
        order.verify(execution).closeMagazine(SOURCE_MAG);
        order.verify(execution).carryMove(DEVICE, CarryTarget.toDrive(DEVICE, DRIVE));
        order.verify(execution).ejectTray(DRIVE);
        order.verify(execution).placeDisc(DEVICE, DISC, LocationType.DRIVE, DRIVE.value());
        order.verify(execution).retractTray(DRIVE);
    }

    @Test
    void slotMoveUsesTargetMagazineSteps() {
        allOk();
        MovePlan plan = MovePlan.of(MovePlan.Kind.MOVE, SOURCE, TARGET, null, List.of(
                MoveStep.OPEN_SOURCE, MoveStep.PICK_DISC, MoveStep.CLOSE_SOURCE,
                MoveStep.CARRY_TO_TARGET, MoveStep.ROTATE_TO_TARGET,
                MoveStep.OPEN_TARGET, MoveStep.PLACE_DISC, MoveStep.CLOSE_TARGET));

        DiscMoveResult result = service.executeMove(plan, slotContext(), execution);

        assertTrue(result.success());
        InOrder order = inOrder(execution);
        order.verify(execution).openMagazine(SOURCE_MAG);
        order.verify(execution).pickDisc(DEVICE, DISC, SOURCE);
        order.verify(execution).closeMagazine(SOURCE_MAG);
        order.verify(execution).carryMove(DEVICE, CarryTarget.toSlot(DEVICE, TARGET));
        order.verify(execution).rotateDrum(DEVICE, TARGET.column());
        order.verify(execution).openMagazine(TARGET_MAG);
        order.verify(execution).placeDisc(DEVICE, DISC, LocationType.SLOT, (long) TARGET.discIndex());
        order.verify(execution).closeMagazine(TARGET_MAG);
    }

    @Test
    void failureStopsAndKeepsCompletedSteps() {
        when(execution.rotateDrum(DEVICE, SOURCE.column())).thenReturn(DeviceResult.ok());
        when(execution.openMagazine(SOURCE_MAG)).thenReturn(DeviceResult.ok());
        when(execution.pickDisc(DEVICE, DISC, SOURCE)).thenReturn(DeviceResult.fail("E_PICK", "卡盘"));
        MovePlan plan = MovePlan.of(MovePlan.Kind.LOAD, SOURCE, null, DRIVE, List.of(
                MoveStep.ROTATE_TO_SOURCE, MoveStep.OPEN_SOURCE, MoveStep.PICK_DISC,
                MoveStep.CLOSE_SOURCE, MoveStep.CARRY_TO_TARGET, MoveStep.EJECT_TRAY,
                MoveStep.PLACE_DISC, MoveStep.RETRACT_TRAY));

        DiscMoveResult result = service.executeMove(plan, context(), execution);

        assertFalse(result.success());
        assertEquals(MoveStep.PICK_DISC, result.failedStep());
        assertEquals("E_PICK", result.errorCode());
        assertEquals(2, result.completedSteps().size());
        verify(execution, never()).closeMagazine(any());
        verify(execution, never()).carryMove(any(), any());
    }

    @Test
    void successfulStepsCollectDomainEvents() {
        allOk();
        DomainEvent event = mock(DomainEvent.class);
        when(device.pullEvents()).thenReturn(List.of(event));
        MovePlan plan = MovePlan.of(MovePlan.Kind.LOAD, SOURCE, null, DRIVE,
                List.of(MoveStep.OPEN_SOURCE));

        DiscMoveResult result = service.executeMove(plan, context(), execution);

        assertTrue(result.success());
        assertEquals(1, result.events().size());
    }

    @Test
    void alignedPlanSkipsRotate() {
        allOk();
        MovePlan plan = MovePlan.of(MovePlan.Kind.LOAD, SOURCE, null, DRIVE,
                List.of(MoveStep.OPEN_SOURCE, MoveStep.PICK_DISC, MoveStep.CLOSE_SOURCE));

        DiscMoveResult result = service.executeMove(plan, context(), execution);

        assertTrue(result.success());
        verify(execution, never()).rotateDrum(any(), any());
    }

    @Test
    void returnDiscExecutesDriveToSlot() {
        allOk();
        MovePlan plan = MovePlan.of(MovePlan.Kind.RETURN, null, TARGET, DRIVE, List.of(
                MoveStep.EJECT_TRAY, MoveStep.PICK_FROM_DRIVE, MoveStep.RETRACT_TRAY,
                MoveStep.CARRY_TO_TARGET, MoveStep.ROTATE_TO_TARGET,
                MoveStep.OPEN_TARGET, MoveStep.PLACE_DISC, MoveStep.CLOSE_TARGET));

        DiscMoveResult result = service.executeReturn(plan, context(), execution);

        assertTrue(result.success());
        InOrder order = inOrder(execution);
        order.verify(execution).ejectTray(DRIVE);
        order.verify(execution).pickDisc(DEVICE, DISC, null);
        order.verify(execution).retractTray(DRIVE);
        order.verify(execution).carryMove(DEVICE, CarryTarget.toSlot(DEVICE, TARGET));
        order.verify(execution).rotateDrum(DEVICE, TARGET.column());
        order.verify(execution).openMagazine(TARGET_MAG);
        order.verify(execution).placeDisc(DEVICE, DISC, LocationType.SLOT, (long) TARGET.discIndex());
        order.verify(execution).closeMagazine(TARGET_MAG);
    }

    @Test
    void moveResolvesBusinessIntent() {
        DiscLocation.InMagazineSlot from = new DiscLocation.InMagazineSlot(SOURCE_MAG, SOURCE.discIndex());
        DiscLocation.InDrive to = new DiscLocation.InDrive(DRIVE);
        MovePlan plan = MovePlan.of(MovePlan.Kind.LOAD, SOURCE, null, DRIVE,
                List.of(MoveStep.OPEN_SOURCE));
        when(discRepository.getById(DISC)).thenReturn(disc);
        when(disc.getDeviceId()).thenReturn(1L);
        when(deviceRepository.load(any())).thenReturn(device);
        when(magazineRepository.getById(SOURCE_MAG)).thenReturn(source);
        when(driveRepository.getById(DRIVE)).thenReturn(drive);
        when(source.toPosition(SOURCE.discIndex())).thenReturn(SOURCE);
        when(planner.planLoad(any(), any(), any(), any(), any(), any())).thenReturn(plan);
        when(execution.openMagazine(SOURCE_MAG)).thenReturn(DeviceResult.ok());

        DiscMoveResult result = service.move(DISC, from, to);

        assertTrue(result.success());
        assertEquals(1, result.completedSteps().size());
    }

    private DiscMoveContext context() {
        return new DiscMoveContext(TASK, device, source, target, drive, disc, SOURCE, TARGET);
    }

    private DiscMoveContext slotContext() {
        return new DiscMoveContext(TASK, device, source, target, null, disc, SOURCE, TARGET);
    }

    private void allOk() {
        when(execution.rotateDrum(any(), any())).thenReturn(DeviceResult.ok());
        when(execution.openMagazine(any())).thenReturn(DeviceResult.ok());
        when(execution.closeMagazine(any())).thenReturn(DeviceResult.ok());
        when(execution.pickDisc(any(), any(), any())).thenReturn(DeviceResult.ok());
        when(execution.pickDisc(any(), any(), isNull())).thenReturn(DeviceResult.ok());
        when(execution.carryMove(any(), any())).thenReturn(DeviceResult.ok());
        when(execution.ejectTray(any())).thenReturn(DeviceResult.ok());
        when(execution.placeDisc(any(), any(), any(), any())).thenReturn(DeviceResult.ok());
        when(execution.retractTray(any())).thenReturn(DeviceResult.ok());
    }
}


