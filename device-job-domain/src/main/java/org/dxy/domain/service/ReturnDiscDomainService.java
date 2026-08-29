package org.dxy.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Burn;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Robot;
import org.dxy.domain.model.vo.id.BurnId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.BurnRepository;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.RobotRepository;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReturnDiscDomainService {

    private final BurnRepository burnRepository;
    private final DiscRepository discRepository;
    private final DriveRepository driveRepository;
    private final RobotRepository robotRepository;
    private final DeviceExecution deviceExecution;

    /**
     * 还盘：加载 Burn / Disc / Drive / Robot 聚合，协调状态变更。
     *
     * @return 还盘结果，含更新后的聚合引用（供应用层发布领域事件）
     */
    public ReturnResult returnDisc(BurnId burnId, DiscId discId, DriveId driveId) {
        log.info("[ReturnDomain] 还盘 | burnId={}, discId={}, driveId={}",
                burnId.value(), discId.value(), driveId.value());

        Burn process = burnRepository.getById(burnId);
        if (process == null) {
            log.warn("[ReturnDomain] 未找到 Burn | burnId={}", burnId.value());
            return ReturnResult.failed("PROCESS_NOT_FOUND", "burn process not found");
        }

        Disc disc = discRepository.getById(discId);
        Drive drive = driveRepository.getById(driveId);

        Robot robot = robotRepository.findAvailable();
        if (robot == null) {
            log.warn("[ReturnDomain] 无可用机械手 | burnId={}", burnId.value());
            process.fail("NO_ROBOT", "no available robot");
            burnRepository.update(process);
            return ReturnResult.failed("NO_ROBOT", "no available robot");
        }

        robot.startMove();
        robotRepository.update(robot);

        DeviceResult result = deviceExecution.returnDisc(burnId, discId, driveId);

        if (result.isSuccess()) {
            disc.returnToSlot(burnId);
            drive.unload(burnId);
            process.returnDisc();

            discRepository.save(disc);
            driveRepository.save(drive);
            burnRepository.update(process);

            robot.completeMove();
            robotRepository.update(robot);

            log.info("[ReturnDomain] 还盘成功 | burnId={}", burnId.value());
            return new ReturnResult(result, process, disc, drive);
        }

        log.warn("[ReturnDomain] 还盘失败 | burnId={}, error={}", burnId.value(), result.getMessage());
        robot.failMove();
        robotRepository.update(robot);
        process.fail(result.getErrorCode(), result.getMessage());
        burnRepository.update(process);
        return new ReturnResult(result, process, disc, drive);
    }

    public record ReturnResult(DeviceResult deviceResult, Burn process, Disc disc, Drive drive) {
        public static ReturnResult failed(String code, String message) {
            return new ReturnResult(DeviceResult.fail(code, message), null, null, null);
        }
    }
}
