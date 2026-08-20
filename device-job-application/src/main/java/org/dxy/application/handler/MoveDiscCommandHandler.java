package org.dxy.application.handler;

import com.google.common.eventbus.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.DeviceExecution;
import org.dxy.domain.command.burn.MoveDiscCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.BurnProcess;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Robot;
import org.dxy.domain.port.repository.BurnProcessRepository;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.RobotRepository;
import org.dxy.type.dto.DeviceResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component("MoveDiscCommand")
public class MoveDiscCommandHandler implements CommandHandler<MoveDiscCommand> {

    private final BurnProcessRepository burnProcessRepository;
    private final DiscRepository discRepository;
    private final DriveRepository driveRepository;
    private final RobotRepository robotRepository;
    private final DeviceExecution deviceExecution;

    @Autowired @Lazy
    private CommandDispatcher dispatcher;

    @Autowired @Lazy
    private EventBus eventBus;

    public MoveDiscCommandHandler(BurnProcessRepository burnProcessRepository,
                                   DiscRepository discRepository, DriveRepository driveRepository,
                                   RobotRepository robotRepository, DeviceExecution deviceExecution) {
        this.burnProcessRepository = burnProcessRepository;
        this.discRepository = discRepository;
        this.driveRepository = driveRepository;
        this.robotRepository = robotRepository;
        this.deviceExecution = deviceExecution;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handle(MoveDiscCommand command) {
        log.info("[Handler] 移盘 | processId={}, discId={}, driveId={}",
                command.processId().value(), command.discId().value(), command.driveId().value());

        BurnProcess process = burnProcessRepository.getById(command.processId());
        if (process == null) {
            log.warn("[Handler] 未找到 BurnProcess | processId={}", command.processId().value());
            return;
        }

        Disc disc = discRepository.getById(command.discId());
        Drive drive = driveRepository.getById(command.driveId());

        Robot robot = robotRepository.findAvailable();
        if (robot == null) {
            log.warn("[Handler] 无可用机械手 | processId={}", command.processId().value());
            process.fail("NO_ROBOT", "no available robot");
            burnProcessRepository.update(process);
            return;
        }

        robot.startMove();
        robotRepository.update(robot);

        DeviceResult result = deviceExecution.moveDisc(command.processId(), command.discId(), command.driveId());

        if (result.isSuccess()) {
            disc.confirmMoved(command.driveId(), null, null, robot.getRobotId());
            drive.confirmLoaded(command.discId(), null, null);

            process.confirmMoved();

            discRepository.update(disc);
            driveRepository.update(drive);
            burnProcessRepository.update(process);

            robot.completeMove();
            robotRepository.update(robot);

            List<DomainEvent> events = new ArrayList<>();
            events.addAll(disc.pullEvents());
            events.addAll(drive.pullEvents());

            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            events.forEach(eventBus::post);
                        }
                    });
        } else {
            log.warn("[Handler] 移盘失败 | processId={}, error={}", command.processId().value(), result.getMessage());
            robot.failMove();
            robotRepository.update(robot);
            process.fail(result.getErrorCode(), result.getMessage());
            burnProcessRepository.update(process);
        }
    }
}
