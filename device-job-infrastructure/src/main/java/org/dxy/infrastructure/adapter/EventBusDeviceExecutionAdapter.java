package org.dxy.infrastructure.adapter;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import org.dxy.application.port.DeviceExecutionPort;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.command.device.ExecuteBurnCommand;
import org.dxy.type.command.device.ExecuteDiscMoveCommand;
import org.dxy.type.command.device.ExecuteDiscReturnCommand;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EventBusDeviceExecutionAdapter implements DeviceExecutionPort {

    private final EventBus eventBus;

    @Override
    public void moveDisc(TaskId taskId, DiscId discId, DriveId driveId) {
        eventBus.post(new ExecuteDiscMoveCommand(
                taskId.getValue(),
                discId.getValue(),
                driveId.getValue()));
    }

    @Override
    public void burn(TaskId taskId, DiscId discId, DriveId driveId) {
        eventBus.post(ExecuteBurnCommand.builder()
                .taskId(taskId.getValue())
                .discId(discId.getValue())
                .driveId(driveId.getValue())
                .build());
    }

    @Override
    public void returnDisc(TaskId taskId, DiscId discId, DriveId driveId) {
        eventBus.post(ExecuteDiscReturnCommand.builder()
                .taskId(taskId.getValue())
                .discId(discId.getValue())
                .driveId(driveId.getValue())
                .build());
    }
}
