package org.dxy.cases.process.scan;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import org.dxy.cases.disc.DiscSideProvisioner;
import org.dxy.cases.support.TaskDeviceResolver;
import org.dxy.domain.event.exec.ScanCompletedEvent;
import org.dxy.domain.event.exec.ScanFailedEvent;
import org.dxy.domain.event.exec.ScanStartedEvent;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.DiscSide;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.DiscScanResult;
import org.dxy.cases.port.out.DeviceExecution;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DiscSideRepository;
import org.springframework.stereotype.Component;

/**
 * 扫描结果阶段。
 */
@Component
@RequiredArgsConstructor
public class ScanProcess {
    private final TaskDeviceResolver deviceResolver;

    private final ScanTaskSupport support;
    private final DeviceExecution deviceExecution;
    private final DiscRepository discRepository;
    private final DiscSideRepository discSideRepository;
    private final DiscSideProvisioner discSideProvisioner;
    private final EventBus eventBus;

    public void execute(Task task) {
        DiscScanResult result = deviceExecution.startScan(support.driveId(task));
        eventBus.post(ScanStartedEvent.builder()
                .deviceId(deviceResolver.resolve(task)).taskId(task.getTaskId())
                .discId(support.discId(task)).driveId(support.driveId(task)).build());
        if (result.success()) {
            Disc disc = discRepository.getById(support.discId(task));
            if (disc == null) {
                throw new IllegalStateException("光盘不存在: " + support.discId(task).value());
            }
            if (result.model() != null) {
                disc.confirmSpec(result.model());
                discRepository.save(disc);
                disc.pullEvents().forEach(eventBus::post);
            }
            discSideProvisioner.ensureSides(disc);
            DiscSide side = discSideRepository.findByDiscIdAndSide(disc.getDiscId(), disc.getFaceUpSide());
            if (side != null && result.sideStatus() != null) {
                side.applyScanStatus(result.sideStatus());
                discSideRepository.save(side);
            }
            eventBus.post(ScanCompletedEvent.builder()
                    .deviceId(deviceResolver.resolve(task)).taskId(task.getTaskId())
                    .discId(support.discId(task)).driveId(support.driveId(task))
                    .model(result.model()).side(disc.getFaceUpSide()).sideStatus(result.sideStatus()).build());
        } else {
            eventBus.post(ScanFailedEvent.builder()
                    .deviceId(deviceResolver.resolve(task)).taskId(task.getTaskId())
                    .discId(support.discId(task)).driveId(support.driveId(task))
                    .errorCode(result.errorCode() != null ? result.errorCode() : "EXECUTE_FAILED")
                    .reason(result.message() != null ? result.message() : "执行失败")
                    .build());
        }
    }
}
