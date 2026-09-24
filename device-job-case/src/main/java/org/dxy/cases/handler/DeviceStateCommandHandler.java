package org.dxy.cases.handler;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.command.disc.MarkDiscAbnormalCommand;
import org.dxy.domain.command.drive.MarkDriveBusyCommand;
import org.dxy.domain.command.drive.MarkDriveFaultCommand;
import org.dxy.domain.command.drive.MarkDriveIdleCommand;
import org.dxy.domain.command.robot.MarkRobotFaultCommand;
import org.dxy.domain.command.robot.UpdateRobotArmPositionCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.RobotArm;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.RobotArmRepository;
import org.dxy.type.constant.DriveStatus;
import org.springframework.stereotype.Component;

/**
 * 设备/资源状态登记命令处理器：把外部硬件事实或补偿意图转成的命令落到聚合。
 */
@Component
@RequiredArgsConstructor
public class DeviceStateCommandHandler {

    private final DriveRepository driveRepository;
    private final RobotArmRepository robotArmRepository;
    private final DiscRepository discRepository;
    private final EventBus eventBus;

    public void handle(MarkDriveBusyCommand command) {
        changeDriveStatus(command.driveId(), DriveStatus.BUSY);
    }

    public void handle(MarkDriveIdleCommand command) {
        changeDriveStatus(command.driveId(), DriveStatus.IDLE);
    }

    public void handle(MarkDriveFaultCommand command) {
        changeDriveStatus(command.driveId(), DriveStatus.FAULT);
    }

    public void handle(UpdateRobotArmPositionCommand command) {
        RobotArm robot = robotArmRepository.getById(command.robotId());
        robot.arriveAt(command.zPosition());
        robotArmRepository.save(robot);
        flush(robot);
    }

    public void handle(MarkRobotFaultCommand command) {
        RobotArm robot = robotArmRepository.getById(command.robotId());
        robot.markFault(command.reason());
        robotArmRepository.save(robot);
        flush(robot);
    }

    public void handle(MarkDiscAbnormalCommand command) {
        Disc disc = discRepository.getById(command.discId());
        if (disc == null) {
            return;
        }
        disc.markAbnormal(command.taskId());
        discRepository.save(disc);
        flush(disc);
    }

    private void changeDriveStatus(org.dxy.domain.model.vo.id.DriveId driveId, DriveStatus status) {
        Drive drive = driveRepository.getById(driveId);
        if (drive == null || drive.getStatus() == status) {
            return;
        }
        drive.changeStatus(status);
        driveRepository.save(drive);
        flush(drive);
    }

    private void flush(org.dxy.domain.model.aggregate.Aggregate aggregate) {
        for (DomainEvent event : aggregate.pullEvents()) {
            eventBus.post(event);
        }
    }
}
