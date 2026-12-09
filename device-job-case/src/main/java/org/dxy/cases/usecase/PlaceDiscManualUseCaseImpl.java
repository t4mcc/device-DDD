package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.PlaceDiscManualUseCase;
import org.dxy.cases.policy.StateSyncPolicy;
import org.dxy.cases.support.HardwareResults;
import org.dxy.cases.support.TransactionRunner;
import org.dxy.domain.command.robot.PlaceDiscManualCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.cases.port.out.DeviceExecution;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.model.vo.LocationType;
import org.dxy.domain.model.vo.DeviceResult;
import org.springframework.stereotype.Component;

/**
 * 机械手放置当前携带的光盘（操作员/维护手动控制）。
 * <p>同步：DRIVE 交盘到光驱；SLOT 按光盘原位归还。硬件成功后再更新机械手与
 * 光盘/盘匣/光驱台账（复用 {@link StateSyncPolicy}，与 Saga 同一套同步）。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PlaceDiscManualUseCaseImpl implements PlaceDiscManualUseCase {

    private static final String ACTION_DRIVE = "交盘到光驱";
    private static final String ACTION_SLOT = "归还盘匣";

    private final DeviceRepository deviceRepository;
    private final DiscRepository discRepository;
    private final MagazineRepository magazineRepository;
    private final DeviceExecution deviceExecution;
    private final StateSyncPolicy stateSyncPolicy;
    private final TransactionRunner transactionRunner;
    private final EventBus eventBus;

    @Override
    public DeviceResult execute(PlaceDiscManualCommand command) {
        if (command.deviceId() == null) {
            return HardwareResults.notFound("缺少设备ID");
        }
        Device device = deviceRepository.getById(command.deviceId());
        if (device == null) {
            return HardwareResults.notFound("设备不存在: " + command.deviceId().value());
        }
        DiscId discId;
        try {
            Disc carried = discRepository.findCarried(command.deviceId());
            if (carried == null) {
                throw new IllegalStateException("机械手未携带光盘");
            }
            discId = carried.getDiscId();
        } catch (IllegalStateException e) {
            return DeviceResult.fail("NO_DISC", e.getMessage());
        }
        Disc disc = discRepository.getById(discId);
        if (disc == null) {
            return HardwareResults.notFound("光盘不存在: " + discId.value());
        }
        boolean toDrive = command.targetType() == LocationType.DRIVE;
        String action = toDrive ? ACTION_DRIVE : ACTION_SLOT;
        if (toDrive && command.targetRef() == null) {
            return DeviceResult.fail("INVALID_TARGET", "未指定目标光驱");
        }
        Long targetRef;
        try {
            targetRef = toDrive ? command.targetRef() : homeRef(disc);
        } catch (IllegalStateException e) {
            return DeviceResult.fail("INVALID_TARGET", e.getMessage());
        }
        if (targetRef == null) {
            return DeviceResult.fail("INVALID_TARGET", "光盘没有有效归还位置");
        }

        DeviceResult result = HardwareResults.ensure(
                deviceExecution.placeDisc(command.deviceId(), discId, command.targetType(), targetRef), action);
        if (!result.isSuccess()) {
            log.warn("[{}] 硬件失败 | deviceId={}, discId={}, code={}, message={}",
                    action, command.deviceId().value(), discId.value(), result.getErrorCode(), result.getMessage());
            return result;
        }

        transactionRunner.run(() -> {
            device.placeDisc(command.taskId(), discId, command.targetType(), targetRef);
            deviceRepository.save(device);
            if (toDrive) {
                stateSyncPolicy.onDiscPlacedToDrive(command.taskId(), discId,
                        DriveId.builder().value(command.targetRef()).build());
            } else {
                DiscLocation home = disc.getHomeLocation();
                if (home instanceof DiscLocation.InMagazineSlot slot) {
                    Magazine magazine = magazineRepository.getById(slot.magazineId());
                    if (magazine != null) {
                        stateSyncPolicy.onDiscReturned(
                                command.taskId(), discId, magazine, magazine.toPosition(slot.discSlot()));
                    }
                }
            }
        });
        for (DomainEvent event : device.pullEvents()) {
            eventBus.post(event);
        }        log.info("[{}] 成功 | deviceId={}, discId={}, targetRef={}", action,
                command.deviceId().value(), discId.value(), targetRef);
        return DeviceResult.ok();
    }

    /** 归还盘匣时的硬件目标引用（与 Saga 一致：取原位匣内位置） */
    private Long homeRef(Disc disc) {
        return (long) disc.requireHomeMagazineLocation().discSlot();
    }
}
