package org.dxy.domain.service.impl;

import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.entity.RobotArm;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.service.DiscMoveContext;
import org.dxy.domain.service.DiscMoveResult;
import org.dxy.type.constant.DiscStatus;
import org.dxy.type.constant.DriveStatus;
import org.dxy.type.constant.LocationType;
import org.dxy.type.constant.RobotStatus;
import org.dxy.type.dto.DeviceResult;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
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
    private final RobotArm robot = mock(RobotArm.class);
    private final Magazine source = mock(Magazine.class);
    private final Magazine target = mock(Magazine.class);
    private final Drive drive = mock(Drive.class);
    private final Disc disc = mock(Disc.class);
    private final DeviceExecution execution = mock(DeviceExecution.class);
    private final DiscMoveServiceImpl service = new DiscMoveServiceImpl(execution);

    DiscMoveServiceImplTest() {
        when(device.getDeviceId()).thenReturn(DEVICE);
        when(device.getRobot()).thenReturn(robot);
        when(robot.getStatus()).thenReturn(RobotStatus.IDLE);
        when(robot.getCarryingDiscId()).thenReturn(null);
        when(source.getMagazineId()).thenReturn(SOURCE_MAG);
        when(target.getMagazineId()).thenReturn(TARGET_MAG);
        when(source.toPosition(SOURCE.discIndex())).thenReturn(SOURCE);
        when(target.toPosition(TARGET.discIndex())).thenReturn(TARGET);
        when(source.getSlots()).thenReturn(Map.of(SOURCE.discIndex(), DISC));
        when(target.getSlots()).thenReturn(Map.of());
        when(drive.getDriveId()).thenReturn(DRIVE);
        when(drive.getStatus()).thenReturn(DriveStatus.IDLE);
        when(disc.getDiscId()).thenReturn(DISC);
        when(disc.isInLibrary()).thenReturn(true);
        when(disc.getCurrentLocation()).thenReturn(new DiscLocation.InDrive(DRIVE));
        when(device.pullEvents()).thenReturn(List.of());
        when(source.pullEvents()).thenReturn(List.of());
        when(target.pullEvents()).thenReturn(List.of());
        when(drive.pullEvents()).thenReturn(List.of());
        when(disc.pullEvents()).thenReturn(List.of());
    }

    @Test
    void slotToDriveExecutesStepsAndRotatesAtRuntime() {
        allOk();
        when(device.isAlignedTo(SOURCE.column())).thenReturn(false);

        DiscMoveResult result = service.move(slotToDriveContext());

        assertTrue(result.success());
        assertNull(result.failedStep());
        InOrder order = inOrder(execution);
        order.verify(execution).rotateDrum(DEVICE, SOURCE.column());
        order.verify(execution).openMagazine(SOURCE_MAG);
        order.verify(execution).pickDisc(DEVICE, DISC, SOURCE);
        order.verify(execution).closeMagazine(SOURCE_MAG);
        order.verify(execution).carryMove(DEVICE, CarryTarget.toDrive(DEVICE, DRIVE));
        order.verify(execution).ejectTray(DRIVE);
        order.verify(execution).placeDisc(DEVICE, DISC, LocationType.DRIVE, DRIVE.value());
        order.verify(execution).retractTray(DRIVE);
        verify(source).releaseSlot(TASK, SOURCE.discIndex());
        verify(drive).loadDisc(TASK, DISC);
        verify(disc).updateLocation(TASK, DiscStatus.IN_DRIVE, new DiscLocation.InDrive(DRIVE));
    }

    @Test
    void slotToSlotExecutesStepsAndRotatesForTarget() {
        allOk();
        when(device.isAlignedTo(SOURCE.column())).thenReturn(true);
        when(device.isAlignedTo(TARGET.column())).thenReturn(false);

        DiscMoveResult result = service.move(slotToSlotContext());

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
        verify(source).releaseSlot(TASK, SOURCE.discIndex());
        verify(target).occupySlot(TASK, TARGET.discIndex(), DISC);
        verify(disc).updateLocation(TASK, DiscStatus.IN_LIBRARY,
                new DiscLocation.InMagazineSlot(TARGET_MAG, TARGET.discIndex()));
    }

    @Test
    void failureStopsAndCompensatesOpenedMagazines() {
        when(execution.rotateDrum(DEVICE, SOURCE.column())).thenReturn(DeviceResult.ok());
        when(execution.openMagazine(SOURCE_MAG)).thenReturn(DeviceResult.ok());
        when(execution.pickDisc(DEVICE, DISC, SOURCE)).thenReturn(DeviceResult.fail("E_PICK", "鍗＄洏"));
        when(device.isAlignedTo(SOURCE.column())).thenReturn(false);

        DiscMoveResult result = service.move(slotToDriveContext());

        assertFalse(result.success());
        assertEquals(org.dxy.domain.service.MoveStep.PICK_DISC, result.failedStep());
        assertEquals("E_PICK", result.errorCode());
        verify(execution, never()).carryMove(any(), any());
        verify(execution).closeMagazine(SOURCE_MAG);
    }

    @Test
    void driveToSlotExecutesReturnSteps() {
        allOk();
        when(disc.getCurrentLocation()).thenReturn(new DiscLocation.InDrive(DRIVE));
        when(device.isAlignedTo(TARGET.column())).thenReturn(true);

        DiscMoveResult result = service.move(driveToSlotContext());

        assertTrue(result.success());
        InOrder order = inOrder(execution);
        order.verify(execution).ejectTray(DRIVE);
        order.verify(execution).pickDisc(DEVICE, DISC, null);
        order.verify(execution).retractTray(DRIVE);
        order.verify(execution).carryMove(DEVICE, CarryTarget.toSlot(DEVICE, TARGET));
        order.verify(execution).openMagazine(TARGET_MAG);
        order.verify(execution).placeDisc(DEVICE, DISC, LocationType.SLOT, (long) TARGET.discIndex());
        order.verify(execution).closeMagazine(TARGET_MAG);
        verify(drive).release(TASK);
        verify(target).occupySlot(TASK, TARGET.discIndex(), DISC);
        verify(disc).updateLocation(TASK, DiscStatus.IN_LIBRARY,
                new DiscLocation.InMagazineSlot(TARGET_MAG, TARGET.discIndex()));
    }

    @Test
    void successfulStepsReturnDomainEvents() {
        allOk();
        DomainEvent event = mock(DomainEvent.class);
        when(device.pullEvents()).thenReturn(List.of(event));
        when(device.isAlignedTo(SOURCE.column())).thenReturn(true);

        DiscMoveResult result = service.move(slotToDriveContext());

        assertTrue(result.success());
        assertTrue(result.events().size() > 0);
    }

    private DiscMoveContext.SlotToDrive slotToDriveContext() {
        return new DiscMoveContext.SlotToDrive(TASK, disc, device, source,
                new DiscLocation.InMagazineSlot(SOURCE_MAG, SOURCE.discIndex()), drive,
                new DiscLocation.InDrive(DRIVE));
    }

    private DiscMoveContext.SlotToSlot slotToSlotContext() {
        return new DiscMoveContext.SlotToSlot(TASK, disc, device, source,
                new DiscLocation.InMagazineSlot(SOURCE_MAG, SOURCE.discIndex()), target,
                new DiscLocation.InMagazineSlot(TARGET_MAG, TARGET.discIndex()));
    }

    private DiscMoveContext.DriveToSlot driveToSlotContext() {
        return new DiscMoveContext.DriveToSlot(TASK, disc, device, drive,
                new DiscLocation.InDrive(DRIVE), target,
                new DiscLocation.InMagazineSlot(TARGET_MAG, TARGET.discIndex()));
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
        when(device.isAlignedTo(anyInt())).thenReturn(false);
    }
}

