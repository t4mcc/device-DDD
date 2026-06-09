package org.dxy.application.handler;

import com.google.common.eventbus.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.DeviceExecution;
import org.dxy.domain.command.burn.MoveDiscCommand;
import org.dxy.domain.command.task.TaskFailedCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Robot;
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

    private final DiscRepository discRepository;
    private final DriveRepository driveRepository;
    private final RobotRepository robotRepository;
    private final DeviceExecution deviceExecution;

    @Autowired @Lazy
    private CommandDispatcher dispatcher;

    @Autowired @Lazy
    private EventBus eventBus;

    public MoveDiscCommandHandler(DiscRepository discRepository, DriveRepository driveRepository,
                                   RobotRepository robotRepository, DeviceExecution deviceExecution) {
        this.discRepository = discRepository;
        this.driveRepository = driveRepository;
        this.robotRepository = robotRepository;
        this.deviceExecution = deviceExecution;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handle(MoveDiscCommand command) {
        log.info("[Handler] 移盘 | taskId={}, discId={}, driveId={}",
                command.taskId(), command.discId(), command.driveId());

        Disc disc = discRepository.getById(command.discId());
        Drive drive = driveRepository.getById(command.driveId());

        Robot robot = robotRepository.findAvailable();
        if (robot == null) {
            log.warn("[Handler] 无可用机械手 | taskId={}", command.taskId());
            dispatcher.dispatch(TaskFailedCommand.builder()
                    .taskId(command.taskId()).taskType(command.taskType())
                    .errorCode("NO_ROBOT").errorReason("no available robot")
                    .build());
            return;
        }

        robot.startMove();
        robotRepository.update(robot);

        DeviceResult result = deviceExecution.moveDisc(
                command.taskId(), command.taskType(), command.discId(), command.driveId());

        if (result.isSuccess()) {
            disc.confirmMoved(command.driveId(), command.taskId(), command.taskType(), robot.getRobotId());
            drive.confirmLoaded(command.discId(), command.taskId(), command.taskType());

            discRepository.update(disc);
            driveRepository.update(drive);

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
            log.warn("[Handler] 移盘失败 | taskId={}, error={}", command.taskId(), result.getMessage());
            robot.failMove();
            robotRepository.update(robot);
            dispatcher.dispatch(TaskFailedCommand.builder()
                    .taskId(command.taskId()).taskType(command.taskType())
                    .errorCode(result.getErrorCode()).errorReason(result.getMessage()).build());
        }
    }
}
