package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.PickDiscManualUseCase;
import org.dxy.cases.policy.StateSyncPolicy;
import org.dxy.cases.support.HardwareResults;
import org.dxy.cases.support.TransactionRunner;
import org.dxy.domain.command.robot.PickDiscManualCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.model.vo.DiscStatus;
import org.dxy.domain.model.vo.DeviceResult;
import org.springframework.stereotype.Component;

/**
 * 机械手从指定列/层抓取光盘（操作员/维护手动控制）。
 * <p>同步：先硬件抓取，成功后更新机械手携带状态，并用 {@link StateSyncPolicy}
 * 释放盘匣槽位、把光盘置为机械手携带（与 Saga 同一套台账同步）。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PickDiscManualUseCaseImpl implements PickDiscManualUseCase {

    private static final String ACTION = "抓取光盘";

    private final DeviceRepository deviceRepository;
    private final DiscRepository discRepository;
    private final MagazineRepository magazineRepository;
    private final DeviceExecution deviceExecution;
    private final StateSyncPolicy stateSyncPolicy;
    private final TransactionRunner transactionRunner;
    private final EventBus eventBus;

    @Override
    public DeviceResult execute(PickDiscManualCommand command) {
        if (command.deviceId() == null) {
            return HardwareResults.notFound("缺少设备ID");
        }
        Device device = deviceRepository.getById(command.deviceId());
        if (device == null) {
            return HardwareResults.notFound("设备不存在: " + command.deviceId().value());
        }
        Integer column = command.column();
        Integer layer = command.layer();
        Integer magazineSlot = command.magazineSlot();
        Integer discSlot = command.discSlot();
        if (column == null || layer == null || magazineSlot == null || discSlot == null
                || column < 1 || layer < 1 || magazineSlot < 1 || discSlot < 1) {
            return DeviceResult.fail("INVALID_POSITION",
                    "非法列/层/盘匣位/光盘槽位: " + column + "/" + layer + "/" + magazineSlot + "/" + discSlot);
        }
        Disc disc = discRepository.getOneByPosition(
                command.deviceId(), column, layer, magazineSlot, discSlot);
        if (disc == null) {
            return DeviceResult.fail("NO_DISC",
                    "该盘位无光盘: 列" + column + " 层" + layer
                            + " 盘匣位" + magazineSlot + " 光盘槽位" + discSlot);
        }
        try {
            disc.ensureInLibrary();
        } catch (IllegalStateException e) {
            return DeviceResult.fail("DISC_NOT_IN_LIBRARY",
                    "该盘位光盘不在库: " + disc.getDiscCode() + "（" + e.getMessage() + "）");
        }
        try {
            device.validatePickDisc();
        } catch (IllegalStateException e) {
            return DeviceResult.fail("ROBOT_NOT_PICKABLE", e.getMessage());
        }
        DiscId discId = disc.getDiscId();
        DiscPosition source = new DiscPosition(column, layer, magazineSlot, discSlot);

        DeviceResult result = HardwareResults.ensure(deviceExecution.pickDisc(command.deviceId(), discId, source), ACTION);
        if (!result.isSuccess()) {
            log.warn("[{}] 硬件失败 | deviceId={}, discId={}, code={}, message={}",
                    ACTION, command.deviceId().value(), discId.value(), result.getErrorCode(), result.getMessage());
            return result;
        }

        Magazine magazine = magazineRepository.getOneByCoordinate(
                command.deviceId(), source.column(), source.layer(), source.magazineSlot());
        transactionRunner.run(() -> {
            device.pickDisc(command.taskId(), discId, source);
            deviceRepository.save(device);
            if (magazine != null) {
                stateSyncPolicy.onDiscPicked(command.taskId(), discId, magazine, source.discSlot());
            } else {
                disc.updateLocation(command.taskId(), DiscStatus.CARRIED, new DiscLocation.Carried());
                discRepository.save(disc);
            }
        });
        for (DomainEvent event : device.pullEvents()) {
            eventBus.post(event);
        }
        log.info("[{}] 成功 | deviceId={}, discId={}, source={}", ACTION,
                command.deviceId().value(), discId.value(), source);
        return DeviceResult.ok();
    }
}
