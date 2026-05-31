package org.dxy.application.listener;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandDispatcher;
import org.dxy.domain.command.burn.DiscReturnFailedCommand;
import org.dxy.domain.command.burn.DiscReturnSucceededCommand;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.event.device.DiscReturnCompleted;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DiscReturnCompletedListener {

    private final CommandDispatcher dispatcher;

    @Subscribe
    public void on(DiscReturnCompleted event) {
        log.info("[Device] 还盘完成: taskId={}, success={}", event.taskId(), event.success());
        if (event.success()) {
            dispatcher.dispatch(DiscReturnSucceededCommand.builder()
                    .taskId(TaskId.of(event.taskId()))
                    .discId(DiscId.of(event.discId()))
                    .driveId(DriveId.of(event.driveId()))
                    .build());
        } else {
            dispatcher.dispatch(DiscReturnFailedCommand.builder()
                    .taskId(TaskId.of(event.taskId()))
                    .discId(DiscId.of(event.discId()))
                    .driveId(DriveId.of(event.driveId()))
                    .errorCode(event.errorCode())
                    .errorReason(event.errorMessage())
                    .build());
        }
    }
}
