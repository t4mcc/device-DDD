package org.dxy.domain.service.impl;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.service.DiscMoveContext;
import org.dxy.domain.service.DiscMovePlanner;
import org.dxy.domain.service.DiscMoveResult;
import org.dxy.domain.service.DiscMoveService;
import org.dxy.domain.service.MovePlan;
import org.dxy.domain.service.MoveStep;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.type.constant.LocationType;
import org.dxy.type.dto.DeviceResult;

import java.util.ArrayList;
import java.util.List;

/**
 * 移盘领域服务默认实现：把“移盘 / 还盘”业务意图解析为 {@link MovePlan}，
 * 再按顺序组合盘匣、机械手、光驱的原子能力并驱动聚合状态。
 *
 * <p>只处理连续移盘场景；单独操作盘匣弹出、机械手取盘、光驱弹出等原子能力时，
 * 应直接调用对应聚合方法，不要经过本服务。</p>
 */
@RequiredArgsConstructor
public class DiscMoveServiceImpl implements DiscMoveService {

    private final DiscMovePlanner planner;
    private final DiscRepository discRepository;
    private final DeviceRepository deviceRepository;
    private final MagazineRepository magazineRepository;
    private final DriveRepository driveRepository;
    private final DeviceExecution deviceExecution;

    @Override
    public DiscMoveResult move(DiscId discId, DiscLocation from, DiscLocation to) {
        if (discId == null || from == null || to == null) {
            return failure("INVALID_MOVE_REQUEST", "缺少 discId/from/to");
        }
        Disc disc = discRepository.getById(discId);
        if (disc == null) {
            return failure("DISC_NOT_FOUND", "光盘不存在: " + discId.value());
        }
        Device device = deviceRepository.load(DeviceId.builder().value(disc.getDeviceId()).build());
        if (device == null) {
            return failure("DEVICE_NOT_FOUND", "设备不存在: " + disc.getDeviceId());
        }
        try {
            if (from instanceof DiscLocation.InMagazineSlot sourceLoc
                    && to instanceof DiscLocation.InDrive driveLoc) {
                Magazine source = magazineRepository.getById(sourceLoc.magazineId());
                Drive drive = driveRepository.getById(driveLoc.driveId());
                DiscPosition sourcePos = source.toPosition(sourceLoc.slotIndex());
                MovePlan plan = planner.planLoad(disc, source, device.getRobot(), drive, device, sourcePos);
                DiscMoveContext context = new DiscMoveContext(null, device, source, null,
                        drive, disc, sourcePos, null);
                return executeMove(plan, context, deviceExecution);
            }
            if (from instanceof DiscLocation.InDrive driveLoc
                    && to instanceof DiscLocation.InMagazineSlot targetLoc) {
                Drive drive = driveRepository.getById(driveLoc.driveId());
                Magazine target = magazineRepository.getById(targetLoc.magazineId());
                DiscPosition targetPos = target.toPosition(targetLoc.slotIndex());
                MovePlan plan = planner.planReturn(disc, drive, target, device, targetPos);
                DiscMoveContext context = new DiscMoveContext(null, device, null,
                        target, drive, disc, null, targetPos);
                return executeReturn(plan, context, deviceExecution);
            }
            if (from instanceof DiscLocation.InMagazineSlot sourceLoc
                    && to instanceof DiscLocation.InMagazineSlot targetLoc) {
                Magazine source = magazineRepository.getById(sourceLoc.magazineId());
                Magazine target = magazineRepository.getById(targetLoc.magazineId());
                DiscPosition sourcePos = source.toPosition(sourceLoc.slotIndex());
                DiscPosition targetPos = target.toPosition(targetLoc.slotIndex());
                MovePlan plan = planner.planMove(disc, source, device.getRobot(), target, device,
                        sourcePos, targetPos);
                DiscMoveContext context = new DiscMoveContext(null, device, source, target,
                        null, disc, sourcePos, targetPos);
                return executeMove(plan, context, deviceExecution);
            }
            return failure("UNSUPPORTED_MOVE", "不支持的移盘方向: " + from + " -> " + to);
        } catch (RuntimeException ex) {
            return failure("MOVE_FAILED", ex.getMessage());
        }
    }

    DiscMoveResult executeMove(MovePlan plan, DiscMoveContext context,
                               DeviceExecution deviceExecution) {
        return execute(plan, context, deviceExecution, false);
    }

    DiscMoveResult executeReturn(MovePlan plan, DiscMoveContext context,
                                 DeviceExecution deviceExecution) {
        return execute(plan, context, deviceExecution, true);
    }

    private DiscMoveResult execute(MovePlan plan, DiscMoveContext context,
                                   DeviceExecution deviceExecution, boolean returning) {
        List<MoveStep> completed = new ArrayList<>();
        List<DomainEvent> events = new ArrayList<>();
        for (MoveStep step : plan.getSteps()) {
            try {
                DeviceResult result = apply(step, context, deviceExecution, returning);
                if (!result.isSuccess()) {
                    return failure(step, completed, events, context,
                            result.getErrorCode() != null ? result.getErrorCode() : "MOVE_STEP_FAILED",
                            result.getMessage() != null ? result.getMessage() : "移盘步骤失败");
                }
                completed.add(step);
                collectEvents(context, events);
            } catch (RuntimeException ex) {
                return failure(step, completed, events, context, "MOVE_STEP_FAILED",
                        step + ": " + ex.getMessage());
            }
        }
        return new DiscMoveResult(true, List.copyOf(completed), null, List.copyOf(events), null, null);
    }

    private DeviceResult apply(MoveStep step, DiscMoveContext context,
                               DeviceExecution deviceExecution, boolean returning) {
        return switch (step) {
            case ROTATE_TO_SOURCE -> {
                DiscPosition source = require(context.sourcePosition(), "源槽位");
                yield applyIfSuccess(
                        deviceExecution.rotateDrum(context.device().getDeviceId(), source.column()),
                        () -> context.device().rotateDrum(context.taskId(), source.column()));
            }
            case OPEN_SOURCE -> {
                Magazine source = require(context.sourceMagazine(), "源盘匣");
                yield applyIfSuccess(deviceExecution.openMagazine(source.getMagazineId()),
                        () -> source.open(context.taskId()));
            }
            case PICK_DISC -> {
                Disc disc = require(context.disc(), "光盘");
                DiscPosition source = require(context.sourcePosition(), "源槽位");
                yield applyIfSuccess(
                        deviceExecution.pickDisc(context.device().getDeviceId(), disc.getDiscId(), source),
                        () -> context.device().pickDisc(context.taskId(), disc.getDiscId(), source));
            }
            case PICK_FROM_DRIVE -> {
                Disc disc = require(context.disc(), "光盘");
                yield applyIfSuccess(
                        deviceExecution.pickDisc(context.device().getDeviceId(), disc.getDiscId(), null),
                        () -> context.device().pickDisc(context.taskId(), disc.getDiscId(), null));
            }
            case CLOSE_SOURCE -> {
                Magazine source = require(context.sourceMagazine(), "源盘匣");
                yield applyIfSuccess(deviceExecution.closeMagazine(source.getMagazineId()),
                        () -> source.close(context.taskId()));
            }
            case CARRY_TO_TARGET -> {
                CarryTarget target = carryTarget(context, returning);
                yield applyIfSuccess(
                        deviceExecution.carryMove(context.device().getDeviceId(), target),
                        () -> context.device().carryMove(context.taskId(), context.disc().getDiscId(), target));
            }
            case EJECT_TRAY -> {
                Drive drive = require(context.drive(), "目标光驱");
                yield applyIfSuccess(deviceExecution.ejectTray(drive.getDriveId()),
                        () -> drive.ejectTray(context.taskId()));
            }
            case PLACE_DISC -> {
                boolean toDrive = !returning && context.drive() != null;
                Long targetRef = toDrive
                        ? context.drive().getDriveId().value()
                        : (long) require(context.targetPosition(), "目标槽位").discIndex();
                LocationType type = toDrive ? LocationType.DRIVE : LocationType.SLOT;
                yield applyIfSuccess(
                        deviceExecution.placeDisc(context.device().getDeviceId(),
                                context.disc().getDiscId(), type, targetRef),
                        () -> context.device().placeDisc(context.taskId(), context.disc().getDiscId(), type, targetRef));
            }
            case RETRACT_TRAY -> {
                Drive drive = require(context.drive(), "目标光驱");
                yield applyIfSuccess(deviceExecution.retractTray(drive.getDriveId()),
                        () -> drive.retractTray(context.taskId()));
            }
            case ROTATE_TO_TARGET -> {
                DiscPosition target = require(context.targetPosition(), "目标槽位");
                yield applyIfSuccess(
                        deviceExecution.rotateDrum(context.device().getDeviceId(), target.column()),
                        () -> context.device().rotateDrum(context.taskId(), target.column()));
            }
            case OPEN_TARGET -> {
                Magazine target = require(context.targetMagazine(), "目标盘匣");
                yield applyIfSuccess(deviceExecution.openMagazine(target.getMagazineId()),
                        () -> target.open(context.taskId()));
            }
            case CLOSE_TARGET -> {
                Magazine target = require(context.targetMagazine(), "目标盘匣");
                yield applyIfSuccess(deviceExecution.closeMagazine(target.getMagazineId()),
                        () -> target.close(context.taskId()));
            }
        };
    }

    private DeviceResult applyIfSuccess(DeviceResult result, Runnable action) {
        if (result.isSuccess()) {
            action.run();
        }
        return result;
    }

    private CarryTarget carryTarget(DiscMoveContext context, boolean returning) {
        if (!returning && context.drive() != null) {
            return CarryTarget.toDrive(context.device().getDeviceId(), context.drive().getDriveId());
        }
        return CarryTarget.toSlot(context.device().getDeviceId(),
                require(context.targetPosition(), "目标槽位"));
    }

    private DiscMoveResult failure(String code, String message) {
        return new DiscMoveResult(false, List.of(), null, List.of(), code, message);
    }

    private DiscMoveResult failure(MoveStep step, List<MoveStep> completed, List<DomainEvent> events,
                                   DiscMoveContext context, String code, String message) {
        collectEvents(context, events);
        return new DiscMoveResult(false, List.copyOf(completed), step, List.copyOf(events), code, message);
    }

    private void collectEvents(DiscMoveContext context, List<DomainEvent> events) {
        events.addAll(context.device().pullEvents());
        if (context.sourceMagazine() != null) {
            events.addAll(context.sourceMagazine().pullEvents());
        }
        if (context.targetMagazine() != null) {
            events.addAll(context.targetMagazine().pullEvents());
        }
        if (context.drive() != null) {
            events.addAll(context.drive().pullEvents());
        }
        if (context.disc() != null) {
            events.addAll(context.disc().pullEvents());
        }
    }

    private <T> T require(T value, String name) {
        if (value == null) {
            throw new IllegalStateException("缺少" + name);
        }
        return value;
    }
}
