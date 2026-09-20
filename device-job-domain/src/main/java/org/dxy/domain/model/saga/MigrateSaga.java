package org.dxy.domain.model.saga;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.Location;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MigrateSaga implements Saga<Task> {

    private final DiscRepository discRepository;
    private final DriveRepository driveRepository;
    private final DeviceExecution deviceExecution;

    @Override
    public void start(Task task) {
        log.info("[MigrateSaga] start | taskId={}", task.getTaskId().value());

        DiscId discId = task.getDiscId();
        DriveId driveId = task.getDriveId();

        Disc disc = discRepository.getById(discId);
        Drive drive = driveRepository.getById(driveId);

        if (disc == null || drive == null) {
            task.fail("RESOURCE_NOT_FOUND", "光盘或光驱不存在");
            return;
        }

        disc.bind(task.getSource());
        discRepository.save(disc);

        drive.reserve();
        driveRepository.save(drive);

        moveDisc(task, disc, drive);
    }

    private void moveDisc(Task task, Disc disc, Drive drive) {
        log.info("[MigrateSaga] moveDisc | taskId={}", task.getTaskId().value());

        task.startExecution();

        org.dxy.type.dto.DeviceResult result = deviceExecution.moveDisc(
                task.getSource(),
                Location.drive(drive.getDriveId().value()),
                disc.getDiscId());

        if (result.isSuccess()) {
            disc.loadTo(drive.getDriveId());
            discRepository.save(disc);

            drive.loadDisc(disc.getDiscId());
            driveRepository.save(drive);

            task.startMigrate();
            startMigrate(task, disc, drive);
        } else {
            task.fail("MOVE_FAILED", result.getMessage());
        }
    }

    private void startMigrate(Task task, Disc disc, Drive drive) {
        log.info("[MigrateSaga] startMigrate | taskId={}", task.getTaskId().value());

        org.dxy.type.dto.DeviceResult result = deviceExecution.migrate(drive.getDriveId(), task.getTarget());

        if (result.isSuccess()) {
            task.complete();
            disc.returnTo(task.getTarget());
            discRepository.save(disc);

            drive.release();
            driveRepository.save(drive);
        } else {
            task.fail("MIGRATE_FAILED", result.getMessage());
        }
    }

    @Override
    public void handleEvent(DomainEvent event, Task task) {
        log.info("[MigrateSaga] handleEvent | taskId={}, event={}",
                task.getTaskId().value(), event.getClass().getSimpleName());
    }

    @Override
    public void compensate(Task task) {
        log.warn("[MigrateSaga] compensate | taskId={}", task.getTaskId().value());
    }
}
