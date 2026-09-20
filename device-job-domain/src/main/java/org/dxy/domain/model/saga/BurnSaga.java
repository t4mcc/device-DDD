package org.dxy.domain.model.saga;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.DrivePosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class BurnSaga implements Saga<Task> {

    private final DiscRepository discRepository;
    private final DriveRepository driveRepository;
    private final DeviceExecution deviceExecution;

    @Override
    public void start(Task task) {
        log.info("[BurnSaga] start | taskId={}", task.getTaskId().value());

        DiscId discId = task.getDiscId();
        DriveId driveId = task.getDriveId();

        Disc disc = discRepository.getById(discId);
        Drive drive = driveRepository.getById(driveId);

        if (disc == null || drive == null) {
            task.fail("RESOURCE_NOT_FOUND", "光盘或光驱不存在");
            return;
        }

        disc.bind(disc.getCurrentPosition());
        discRepository.save(disc);

        drive.reserve();
        driveRepository.save(drive);

        moveDisc(task, disc, drive);
    }

    private void moveDisc(Task task, Disc disc, Drive drive) {
        log.info("[BurnSaga] moveDisc | taskId={}, discId={}, driveId={}",
                task.getTaskId().value(), disc.getDiscId().value(), drive.getDriveId().value());

        task.startExecution();

        DiscPosition sourcePosition = disc.getCurrentPosition();
        DrivePosition targetPosition = DrivePosition.builder().driveIndex(drive.getDriveId().value().intValue()).build();

        org.dxy.type.dto.DeviceResult result = deviceExecution.moveDisc(
                sourcePosition,
                targetPosition,
                disc.getDiscId());

        if (result.isSuccess()) {
            disc.loadTo(drive.getDriveId());
            discRepository.save(disc);

            drive.loadDisc(disc.getDiscId());
            driveRepository.save(drive);

            task.startBurn();
            startBurn(task, disc, drive);
        } else {
            task.fail("MOVE_FAILED", result.getMessage());
        }
    }

    private void startBurn(Task task, Disc disc, Drive drive) {
        log.info("[BurnSaga] startBurn | taskId={}", task.getTaskId().value());

        org.dxy.type.dto.DeviceResult result = deviceExecution.burn(drive.getDriveId());

        if (result.isSuccess()) {
            task.startReturn();
            returnDisc(task, disc, drive);
        } else {
            task.fail("BURN_FAILED", result.getMessage());
        }
    }

    private void returnDisc(Task task, Disc disc, Drive drive) {
        log.info("[BurnSaga] returnDisc | taskId={}", task.getTaskId().value());

        DiscPosition targetPosition = disc.getCurrentPosition();
        DrivePosition sourcePosition = DrivePosition.builder().driveIndex(drive.getDriveId().value().intValue()).build();

        org.dxy.type.dto.DeviceResult result = deviceExecution.returnDisc(
                sourcePosition,
                targetPosition,
                disc.getDiscId());

        if (result.isSuccess()) {
            disc.unload();
            disc.returnTo(targetPosition);
            discRepository.save(disc);

            drive.release();
            driveRepository.save(drive);

            task.complete();
        } else {
            task.fail("RETURN_FAILED", result.getMessage());
        }
    }

    @Override
    public void handleEvent(DomainEvent event, Task task) {
        log.info("[BurnSaga] handleEvent | taskId={}, event={}",
                task.getTaskId().value(), event.getClass().getSimpleName());
    }

    @Override
    public void compensate(Task task) {
        log.warn("[BurnSaga] compensate | taskId={}", task.getTaskId().value());
    }
}
