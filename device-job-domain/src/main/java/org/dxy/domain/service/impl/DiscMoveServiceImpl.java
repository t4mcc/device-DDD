package org.dxy.domain.service.impl;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Aggregate;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.entity.RobotArm;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.service.DiscMoveContext;
import org.dxy.domain.service.DiscMoveResult;
import org.dxy.domain.service.DiscMoveService;
import org.dxy.domain.service.MoveStep;
import org.dxy.type.constant.LocationType;
import org.dxy.type.constant.RobotStatus;
import org.dxy.type.constant.DiscStatus;
import org.dxy.type.dto.DeviceResult;

import java.util.ArrayList;
import java.util.List;

/**
 * 移盘领域服务实现：按密封上下文的方向直接执行，旋转在执行时实时判断。
 */
@RequiredArgsConstructor
public class DiscMoveServiceImpl implements DiscMoveService {

    private final DeviceExecution deviceExecution;

    @Override
    public DiscMoveResult move(DiscMoveContext context) {
        if (context == null) {
            return failure("INVALID_MOVE_REQUEST", "缺少移盘上下文");
        }
        return switch (direction(context)) {
            case SLOT_TO_DRIVE -> slotToDrive((DiscMoveContext.SlotToDrive) context);
            case SLOT_TO_SLOT -> slotToSlot((DiscMoveContext.SlotToSlot) context);
            case DRIVE_TO_SLOT -> driveToSlot((DiscMoveContext.DriveToSlot) context);
        };
    }

    private Direction direction(DiscMoveContext context) {
        if (context instanceof DiscMoveContext.SlotToDrive) {
            return Direction.SLOT_TO_DRIVE;
        }
        if (context instanceof DiscMoveContext.SlotToSlot) {
            return Direction.SLOT_TO_SLOT;
        }
        if (context instanceof DiscMoveContext.DriveToSlot) {
            return Direction.DRIVE_TO_SLOT;
        }
        throw new IllegalArgumentException("未知移盘上下文: " + context.getClass());
    }

    private DiscMoveResult slotToDrive(DiscMoveContext.SlotToDrive context) {
        List<MoveStep> completed = new ArrayList<>();
        List<DomainEvent> events = new ArrayList<>();
        try {
            validateCommon(context.disc(), context.device());
            require(context.sourceMagazine() != null, "源盘匣不存在");
            require(context.from() != null, "源槽位缺失");
            require(context.disc().isInLibrary(), "光盘不在库: " + context.disc().getStatus());
            require(containsDisc(context.sourceMagazine(), context.from().slotIndex(), context.disc()),
                    "源槽位没有该光盘");
            require(context.targetDrive() != null, "目标光驱不存在");
            require(context.targetDrive().getCurrentDiscId() == null, "光驱内已有光盘");

            DiscPosition from = context.sourceMagazine().toPosition(context.from().slotIndex());
            rotateIfNeeded(context.device(), from.column(), context.taskId(),
                    MoveStep.ROTATE_TO_SOURCE, completed, events);
            openMagazine(context.sourceMagazine(), context.taskId(), MoveStep.OPEN_SOURCE, completed, events);
            pickDisc(context.device(), context.disc(), context.sourceMagazine(), context.from().slotIndex(),
                    from, context.taskId(), MoveStep.PICK_DISC, completed, events);
            closeMagazine(context.sourceMagazine(), context.taskId(), MoveStep.CLOSE_SOURCE, completed, events);
            carryToDrive(context.device(), context.disc(), context.targetDrive(), context.taskId(),
                    MoveStep.CARRY_TO_TARGET, completed, events);
            ejectTray(context.targetDrive(), context.taskId(), MoveStep.EJECT_TRAY, completed, events);
            placeToDrive(context.device(), context.disc(), context.targetDrive(), context.taskId(),
                    MoveStep.PLACE_DISC, completed, events);
            retractTray(context.targetDrive(), context.taskId(), MoveStep.RETRACT_TRAY, completed, events);
            return success(completed, events);
        } catch (MoveStepException ex) {
            compensate(completed, context, events);
            return failure(ex.step, completed, events, ex.code, ex.getMessage());
        } catch (RuntimeException ex) {
            compensate(completed, context, events);
            return failure(null, completed, events, "MOVE_FAILED", ex.getMessage());
        }
    }

    private DiscMoveResult slotToSlot(DiscMoveContext.SlotToSlot context) {
        List<MoveStep> completed = new ArrayList<>();
        List<DomainEvent> events = new ArrayList<>();
        try {
            validateCommon(context.disc(), context.device());
            require(context.sourceMagazine() != null, "源盘匣不存在");
            require(context.targetMagazine() != null, "目标盘匣不存在");
            require(context.from() != null, "源槽位缺失");
            require(context.to() != null, "目标槽位缺失");
            require(context.disc().isInLibrary(), "光盘不在库: " + context.disc().getStatus());
            require(containsDisc(context.sourceMagazine(), context.from().slotIndex(), context.disc()),
                    "源槽位没有该光盘");
            require(targetSlotFree(context.targetMagazine(), context.to().slotIndex(), context.disc()),
                    "目标槽位已被占用");

            DiscPosition from = context.sourceMagazine().toPosition(context.from().slotIndex());
            DiscPosition to = context.targetMagazine().toPosition(context.to().slotIndex());
            rotateIfNeeded(context.device(), from.column(), context.taskId(),
                    MoveStep.ROTATE_TO_SOURCE, completed, events);
            openMagazine(context.sourceMagazine(), context.taskId(), MoveStep.OPEN_SOURCE, completed, events);
            pickDisc(context.device(), context.disc(), context.sourceMagazine(), context.from().slotIndex(),
                    from, context.taskId(), MoveStep.PICK_DISC, completed, events);
            closeMagazine(context.sourceMagazine(), context.taskId(), MoveStep.CLOSE_SOURCE, completed, events);
            carryToSlot(context.device(), context.disc(), to, context.taskId(),
                    MoveStep.CARRY_TO_TARGET, completed, events);
            rotateIfNeeded(context.device(), to.column(), context.taskId(),
                    MoveStep.ROTATE_TO_TARGET, completed, events);
            openMagazine(context.targetMagazine(), context.taskId(), MoveStep.OPEN_TARGET, completed, events);
            placeToSlot(context.device(), context.disc(), context.targetMagazine(), context.to().slotIndex(), to,
                    context.taskId(), MoveStep.PLACE_DISC, completed, events);
            closeMagazine(context.targetMagazine(), context.taskId(), MoveStep.CLOSE_TARGET, completed, events);
            return success(completed, events);
        } catch (MoveStepException ex) {
            compensate(completed, context, events);
            return failure(ex.step, completed, events, ex.code, ex.getMessage());
        } catch (RuntimeException ex) {
            compensate(completed, context, events);
            return failure(null, completed, events, "MOVE_FAILED", ex.getMessage());
        }
    }

    private DiscMoveResult driveToSlot(DiscMoveContext.DriveToSlot context) {
        List<MoveStep> completed = new ArrayList<>();
        List<DomainEvent> events = new ArrayList<>();
        try {
            validateCommon(context.disc(), context.device());
            require(context.sourceDrive() != null, "源光驱不存在");
            require(context.targetMagazine() != null, "目标盘匣不存在");
            require(context.to() != null, "目标槽位缺失");
            require(context.disc().getCurrentLocation() instanceof DiscLocation.InDrive,
                    "光盘不在光驱内");
            require(targetSlotFree(context.targetMagazine(), context.to().slotIndex(), context.disc()),
                    "目标槽位已被占用");

            DiscPosition to = context.targetMagazine().toPosition(context.to().slotIndex());
            ejectTray(context.sourceDrive(), context.taskId(), MoveStep.EJECT_TRAY, completed, events);
            pickFromDrive(context.device(), context.disc(), context.sourceDrive(), context.taskId(),
                    MoveStep.PICK_FROM_DRIVE, completed, events);
            retractTray(context.sourceDrive(), context.taskId(), MoveStep.RETRACT_TRAY, completed, events);
            carryToSlot(context.device(), context.disc(), to, context.taskId(),
                    MoveStep.CARRY_TO_TARGET, completed, events);
            rotateIfNeeded(context.device(), to.column(), context.taskId(),
                    MoveStep.ROTATE_TO_TARGET, completed, events);
            openMagazine(context.targetMagazine(), context.taskId(), MoveStep.OPEN_TARGET, completed, events);
            placeToSlot(context.device(), context.disc(), context.targetMagazine(), context.to().slotIndex(), to,
                    context.taskId(), MoveStep.PLACE_DISC, completed, events);
            closeMagazine(context.targetMagazine(), context.taskId(), MoveStep.CLOSE_TARGET, completed, events);
            return success(completed, events);
        } catch (MoveStepException ex) {
            compensate(completed, context, events);
            return failure(ex.step, completed, events, ex.code, ex.getMessage());
        } catch (RuntimeException ex) {
            compensate(completed, context, events);
            return failure(null, completed, events, "MOVE_FAILED", ex.getMessage());
        }
    }

    private void rotateIfNeeded(Device device, int column, TaskId taskId,
                                MoveStep step, List<MoveStep> completed, List<DomainEvent> events) {
        if (device.isAlignedTo(column)) {
            return;
        }
        ensureSuccess(deviceExecution.rotateDrum(device.getDeviceId(), column), step);
        device.rotateDrum(taskId, column);
        complete(step, completed, events, device);
    }

    private void openMagazine(Magazine magazine, TaskId taskId, MoveStep step,
                              List<MoveStep> completed, List<DomainEvent> events) {
        ensureSuccess(deviceExecution.openMagazine(magazine.getMagazineId()), step);
        magazine.open(taskId);
        complete(step, completed, events, magazine);
    }

    private void closeMagazine(Magazine magazine, TaskId taskId, MoveStep step,
                               List<MoveStep> completed, List<DomainEvent> events) {
        ensureSuccess(deviceExecution.closeMagazine(magazine.getMagazineId()), step);
        magazine.close(taskId);
        complete(step, completed, events, magazine);
    }

    private void pickDisc(Device device, Disc disc, Magazine sourceMagazine, int slotIndex,
                          DiscPosition source, TaskId taskId,
                          MoveStep step, List<MoveStep> completed, List<DomainEvent> events) {
        ensureSuccess(deviceExecution.pickDisc(device.getDeviceId(), disc.getDiscId(), source), step);
        device.pickDisc(taskId, disc.getDiscId(), source);
        sourceMagazine.releaseSlot(taskId, slotIndex);
        disc.updateLocation(taskId, DiscStatus.CARRIED, new DiscLocation.Carried());
        complete(step, completed, events, device, disc, sourceMagazine);
    }

    private void pickFromDrive(Device device, Disc disc, Drive sourceDrive, TaskId taskId,
                               MoveStep step, List<MoveStep> completed, List<DomainEvent> events) {
        ensureSuccess(deviceExecution.pickDisc(device.getDeviceId(), disc.getDiscId(), null), step);
        device.pickDisc(taskId, disc.getDiscId(), null);
        sourceDrive.release(taskId);
        disc.updateLocation(taskId, DiscStatus.CARRIED, new DiscLocation.Carried());
        complete(step, completed, events, device, disc, sourceDrive);
    }

    private void carryToDrive(Device device, Disc disc, Drive drive, TaskId taskId,
                              MoveStep step, List<MoveStep> completed, List<DomainEvent> events) {
        CarryTarget target = CarryTarget.toDrive(device.getDeviceId(), drive.getDriveId());
        ensureSuccess(deviceExecution.carryMove(device.getDeviceId(), target), step);
        device.carryMove(taskId, disc.getDiscId(), target);
        complete(step, completed, events, device);
    }

    private void carryToSlot(Device device, Disc disc, DiscPosition target, TaskId taskId,
                             MoveStep step, List<MoveStep> completed, List<DomainEvent> events) {
        CarryTarget carryTarget = CarryTarget.toSlot(device.getDeviceId(), target);
        ensureSuccess(deviceExecution.carryMove(device.getDeviceId(), carryTarget), step);
        device.carryMove(taskId, disc.getDiscId(), carryTarget);
        complete(step, completed, events, device);
    }

    private void ejectTray(Drive drive, TaskId taskId, MoveStep step,
                           List<MoveStep> completed, List<DomainEvent> events) {
        ensureSuccess(deviceExecution.ejectTray(drive.getDriveId()), step);
        drive.ejectTray(taskId);
        complete(step, completed, events, drive);
    }

    private void retractTray(Drive drive, TaskId taskId, MoveStep step,
                             List<MoveStep> completed, List<DomainEvent> events) {
        ensureSuccess(deviceExecution.retractTray(drive.getDriveId()), step);
        drive.retractTray(taskId);
        complete(step, completed, events, drive);
    }

    private void placeToDrive(Device device, Disc disc, Drive drive, TaskId taskId,
                              MoveStep step, List<MoveStep> completed, List<DomainEvent> events) {
        ensureSuccess(deviceExecution.placeDisc(device.getDeviceId(), disc.getDiscId(),
                LocationType.DRIVE, drive.getDriveId().value()), step);
        device.placeDisc(taskId, disc.getDiscId(), LocationType.DRIVE, drive.getDriveId().value());
        drive.loadDisc(taskId, disc.getDiscId());
        disc.updateLocation(taskId, DiscStatus.IN_DRIVE, new DiscLocation.InDrive(drive.getDriveId()));
        complete(step, completed, events, device, disc, drive);
    }

    private void placeToSlot(Device device, Disc disc, Magazine targetMagazine, int slotIndex,
                             DiscPosition target, TaskId taskId,
                             MoveStep step, List<MoveStep> completed, List<DomainEvent> events) {
        ensureSuccess(deviceExecution.placeDisc(device.getDeviceId(), disc.getDiscId(),
                LocationType.SLOT, (long) target.discIndex()), step);
        device.placeDisc(taskId, disc.getDiscId(), LocationType.SLOT, (long) target.discIndex());
        targetMagazine.occupySlot(taskId, slotIndex, disc.getDiscId());
        disc.updateLocation(taskId, DiscStatus.IN_LIBRARY,
                new DiscLocation.InMagazineSlot(targetMagazine.getMagazineId(), slotIndex));
        complete(step, completed, events, device, disc, targetMagazine);
    }

    private void complete(MoveStep step, List<MoveStep> completed, List<DomainEvent> events,
                          Object... aggregates) {
        completed.add(step);
        for (Object aggregate : aggregates) {
            if (aggregate instanceof Aggregate a) {
                events.addAll(a.pullEvents());
            }
        }
    }

    private void compensate(List<MoveStep> completed, DiscMoveContext context, List<DomainEvent> events) {
        for (int i = completed.size() - 1; i >= 0; i--) {
            MoveStep step = completed.get(i);
            try {
                if (step == MoveStep.OPEN_SOURCE) {
                    Magazine source = sourceMagazine(context);
                    if (source != null) {
                        deviceExecution.closeMagazine(source.getMagazineId());
                    }
                } else if (step == MoveStep.OPEN_TARGET) {
                    Magazine target = targetMagazine(context);
                    if (target != null) {
                        deviceExecution.closeMagazine(target.getMagazineId());
                    }
                } else if (step == MoveStep.EJECT_TRAY) {
                    Drive drive = drive(context);
                    if (drive != null) {
                        deviceExecution.retractTray(drive.getDriveId());
                    }
                }
            } catch (RuntimeException ignored) {
                // 就地补偿尽力而为；失败保留现场等待人工处理
            }
        }
    }

    private Magazine sourceMagazine(DiscMoveContext context) {
        if (context instanceof DiscMoveContext.SlotToDrive c) {
            return c.sourceMagazine();
        }
        if (context instanceof DiscMoveContext.SlotToSlot c) {
            return c.sourceMagazine();
        }
        return null;
    }

    private Magazine targetMagazine(DiscMoveContext context) {
        if (context instanceof DiscMoveContext.SlotToSlot c) {
            return c.targetMagazine();
        }
        if (context instanceof DiscMoveContext.DriveToSlot c) {
            return c.targetMagazine();
        }
        return null;
    }

    private Drive drive(DiscMoveContext context) {
        if (context instanceof DiscMoveContext.SlotToDrive c) {
            return c.targetDrive();
        }
        if (context instanceof DiscMoveContext.DriveToSlot c) {
            return c.sourceDrive();
        }
        return null;
    }

    private void validateCommon(Disc disc, Device device) {
        require(disc != null, "光盘不存在");
        require(device != null, "设备不存在");
        RobotArm robot = device.getRobot();
        require(robot != null, "机械手不存在");
        require(robot.getCarryingDiscId() == null, "机械手已携带光盘");
        require(robot.getStatus() == RobotStatus.IDLE, "机械手不在空闲状态: " + robot.getStatus());
    }

    private boolean containsDisc(Magazine source, int slotIndex, Disc disc) {
        return disc.getDiscId() != null
                && disc.getDiscId().equals(source.getSlots().get(slotIndex));
    }

    private boolean targetSlotFree(Magazine target, int slotIndex, Disc disc) {
        var occupant = target.getSlots().get(slotIndex);
        return occupant == null || occupant.equals(disc.getDiscId());
    }

    private void ensureSuccess(DeviceResult result, MoveStep step) {
        if (result == null || !result.isSuccess()) {
            String code = result != null && result.getErrorCode() != null
                    ? result.getErrorCode() : "MOVE_STEP_FAILED";
            String message = result != null && result.getMessage() != null
                    ? result.getMessage() : "移盘步骤失败";
            throw new MoveStepException(step, code, message);
        }
    }

    private DiscMoveResult success(List<MoveStep> completed, List<DomainEvent> events) {
        return new DiscMoveResult(true, List.copyOf(completed), null, List.copyOf(events), null, null);
    }

    private DiscMoveResult failure(String code, String message) {
        return new DiscMoveResult(false, List.of(), null, List.of(), code, message);
    }

    private DiscMoveResult failure(MoveStep step, List<MoveStep> completed, List<DomainEvent> events,
                                   String code, String message) {
        return new DiscMoveResult(false, List.copyOf(completed), step, List.copyOf(events), code, message);
    }

    private void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }

    private enum Direction {
        SLOT_TO_DRIVE, SLOT_TO_SLOT, DRIVE_TO_SLOT
    }

    private static class MoveStepException extends RuntimeException {
        private final MoveStep step;
        private final String code;

        private MoveStepException(MoveStep step, String code, String message) {
            super(message);
            this.step = step;
            this.code = code;
        }
    }
}
