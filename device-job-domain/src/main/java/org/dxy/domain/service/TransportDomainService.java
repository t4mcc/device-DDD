package org.dxy.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Robot;
import org.dxy.domain.model.aggregate.TransportJob;
import org.dxy.domain.model.vo.Location;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.JobId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.RobotRepository;
import org.dxy.domain.port.repository.TransportJobRepository;
import org.dxy.type.dto.DeviceResult;
import org.dxy.type.constant.LocationType;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TransportDomainService {

    private final TransportJobRepository transportJobRepository;
    private final DiscRepository discRepository;
    private final DriveRepository driveRepository;
    private final RobotRepository robotRepository;
    private final DeviceExecution deviceExecution;

    /**
     * 执行搬运（物理执行阶段）。
     * <p>由 ExecuteTransportCommandHandler 调用。</p>
     */
    public TransportResult executeMove(JobId jobId, DiscId discId, DriveId driveId) {
        log.info("[TransportDomain] 执行搬运 | jobId={}, discId={}, driveId={}",
                jobId.value(), discId.value(), driveId.value());

        TransportJob job = transportJobRepository.getById(jobId);
        if (job == null) {
            log.warn("[TransportDomain] 未找到 TransportJob | jobId={}", jobId.value());
            return TransportResult.failed("JOB_NOT_FOUND", "transport job not found");
        }

        Disc disc = discRepository.getById(discId);
        Drive drive = driveRepository.getById(driveId);

        // 业务校验
        if (!disc.canMoveTo(drive)) {
            job.fail("DISC_NOT_AVAILABLE", "disc cannot be moved");
            transportJobRepository.update(job);
            return TransportResult.failed("DISC_NOT_AVAILABLE", "disc cannot be moved");
        }
        if (!drive.canLoad(disc)) {
            job.fail("DRIVE_NOT_IDLE", "drive is not idle");
            transportJobRepository.update(job);
            return TransportResult.failed("DRIVE_NOT_IDLE", "drive is not idle");
        }

        Robot robot = robotRepository.findAvailable();
        if (robot == null) {
            log.warn("[TransportDomain] 无可用机械手 | jobId={}", jobId.value());
            job.fail("NO_ROBOT", "no available robot");
            transportJobRepository.update(job);
            return TransportResult.failed("NO_ROBOT", "no available robot");
        }

        robot.startMove();
        robotRepository.update(robot);

        DeviceResult result = deviceExecution.moveDisc(job.getSource(), job.getTarget(), discId);

        if (result.isSuccess()) {
            disc.loadTo(driveId);    // Disc: ALLOCATED → IN_DRIVE
            drive.loadDisc(discId);  // Drive: 记录当前盘片
            job.complete();          // TransportJob: EXECUTING → COMPLETED

            discRepository.save(disc);
            driveRepository.save(drive);
            transportJobRepository.update(job);

            robot.completeMove();
            robotRepository.update(robot);

            log.info("[TransportDomain] 搬运成功 | jobId={}", jobId.value());
            return new TransportResult(result, job, disc, drive);
        }

        log.warn("[TransportDomain] 搬运失败 | jobId={}, error={}", jobId.value(), result.getMessage());
        robot.failMove();
        robotRepository.update(robot);
        job.fail(result.getErrorCode(), result.getMessage());
        transportJobRepository.update(job);
        return new TransportResult(result, job, disc, drive);
    }

    /**
     * 执行还盘（物理执行阶段）。
     */
    public TransportResult executeReturn(JobId jobId, DiscId discId, DriveId driveId) {
        log.info("[TransportDomain] 执行还盘 | jobId={}, discId={}, driveId={}",
                jobId.value(), discId.value(), driveId.value());

        TransportJob job = transportJobRepository.getById(jobId);
        if (job == null) {
            return TransportResult.failed("JOB_NOT_FOUND", "transport job not found");
        }

        Disc disc = discRepository.getById(discId);
        Drive drive = driveRepository.getById(driveId);

        Robot robot = robotRepository.findAvailable();
        if (robot == null) {
            job.fail("NO_ROBOT", "no available robot");
            transportJobRepository.update(job);
            return TransportResult.failed("NO_ROBOT", "no available robot");
        }

        robot.startMove();
        robotRepository.update(robot);

        DeviceResult result = deviceExecution.returnDisc(job.getSource(), job.getTarget(), discId);

        if (result.isSuccess()) {
            disc.unload();           // Disc: IN_DRIVE → AVAILABLE
            drive.unload();          // Drive: BUSY → IDLE
            job.complete();          // TransportJob: EXECUTING → COMPLETED

            discRepository.save(disc);
            driveRepository.save(drive);
            transportJobRepository.update(job);

            robot.completeMove();
            robotRepository.update(robot);

            log.info("[TransportDomain] 还盘成功 | jobId={}", jobId.value());
            return new TransportResult(result, job, disc, drive);
        }

        log.warn("[TransportDomain] 还盘失败 | jobId={}, error={}", jobId.value(), result.getMessage());
        robot.failMove();
        robotRepository.update(robot);
        job.fail(result.getErrorCode(), result.getMessage());
        transportJobRepository.update(job);
        return new TransportResult(result, job, disc, drive);
    }

    public record TransportResult(DeviceResult deviceResult, TransportJob job, Disc disc, Drive drive) {
        public static TransportResult failed(String code, String message) {
            return new TransportResult(DeviceResult.fail(code, message), null, null, null);
        }
    }
}
