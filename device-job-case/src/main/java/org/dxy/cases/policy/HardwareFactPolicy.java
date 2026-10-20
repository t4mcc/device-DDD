package org.dxy.cases.policy;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.handler.DeviceStateCommandHandler;
import org.dxy.cases.listener.EventListener;
import org.dxy.domain.command.drive.MarkDriveBusyCommand;
import org.dxy.domain.command.drive.MarkDriveFaultCommand;
import org.dxy.domain.command.drive.MarkDriveIdleCommand;
import org.dxy.domain.command.robot.MarkRobotFaultCommand;
import org.dxy.domain.command.robot.UpdateRobotArmPositionCommand;
import org.dxy.domain.event.exec.BurnCompletedEvent;
import org.dxy.domain.event.exec.BurnFailedEvent;
import org.dxy.domain.event.exec.BurnStartedEvent;
import org.dxy.domain.event.exec.MigrationCompletedEvent;
import org.dxy.domain.event.exec.MigrationFailedEvent;
import org.dxy.domain.event.exec.MigrationStartedEvent;
import org.dxy.domain.event.exec.ScanCompletedEvent;
import org.dxy.domain.event.exec.ScanFailedEvent;
import org.dxy.domain.event.exec.ScanStartedEvent;
import org.dxy.domain.event.robot.DiscMoveFailedEvent;
import org.dxy.domain.event.robot.DiscMovedEvent;
import org.dxy.domain.model.vo.id.DeviceId;
import org.springframework.stereotype.Component;

/**
 * 外部硬件事实 → 聚合状态更新桥梁（发明确命令，不直接改聚合）。
 * <p>Started → Drive BUSY；Completed → Drive IDLE；Failed → Drive FAULT；
 * DiscMoved → RobotArm Z 轴；DiscMoveFailed → RobotArm 故障。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HardwareFactPolicy implements EventListener<BurnStartedEvent> {

    private static final DeviceId DEMO_DEVICE = DeviceId.builder().value(1L).build();

    private final DeviceStateCommandHandler commandHandler;

    @Subscribe
    @Override
    public void on(BurnStartedEvent event) {
        commandHandler.handle(MarkDriveBusyCommand.builder().driveId(event.driveId()).taskId(event.taskId()).build());
    }

    @Subscribe
    public void on(ScanStartedEvent event) {
        commandHandler.handle(MarkDriveBusyCommand.builder().driveId(event.driveId()).taskId(event.taskId()).build());
    }

    @Subscribe
    public void on(MigrationStartedEvent event) {
        commandHandler.handle(MarkDriveBusyCommand.builder().driveId(event.driveId()).taskId(event.taskId()).build());
    }

    @Subscribe
    public void on(BurnCompletedEvent event) {
        markDriveIdle(event.driveId());
    }

    @Subscribe
    public void on(ScanCompletedEvent event) {
        markDriveIdle(event.driveId());
    }

    @Subscribe
    public void on(MigrationCompletedEvent event) {
        markDriveIdle(event.driveId());
    }

    @Subscribe
    public void on(BurnFailedEvent event) {
        commandHandler.handle(MarkDriveFaultCommand.builder()
                .driveId(event.driveId()).taskId(event.taskId()).reason(event.errorCode()).build());
    }

    @Subscribe
    public void on(ScanFailedEvent event) {
        commandHandler.handle(MarkDriveFaultCommand.builder()
                .driveId(event.driveId()).taskId(event.taskId()).reason(event.errorCode()).build());
    }

    @Subscribe
    public void on(MigrationFailedEvent event) {
        commandHandler.handle(MarkDriveFaultCommand.builder()
                .driveId(event.driveId()).taskId(event.taskId()).reason(event.errorCode()).build());
    }

    @Subscribe
    public void on(DiscMovedEvent event) {
        commandHandler.handle(UpdateRobotArmPositionCommand.builder()
                .deviceId(DEMO_DEVICE)
                .target(event.target())
                .build());
    }

    @Subscribe
    public void on(DiscMoveFailedEvent event) {
        commandHandler.handle(MarkRobotFaultCommand.builder()
                .deviceId(DEMO_DEVICE)
                .reason(event.errorCode() + ": " + event.reason())
                .build());
    }

    private void markDriveIdle(org.dxy.domain.model.vo.id.DriveId driveId) {
        commandHandler.handle(MarkDriveIdleCommand.builder().driveId(driveId).build());
    }
}
