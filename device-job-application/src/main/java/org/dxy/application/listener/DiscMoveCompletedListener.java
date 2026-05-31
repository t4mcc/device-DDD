package org.dxy.application.listener;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandDispatcher;
import org.dxy.domain.command.burn.DiscMoveFailedCommand;
import org.dxy.domain.command.burn.DiscMoveSucceededCommand;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.event.device.DiscMoveCompleted;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DiscMoveCompletedListener {

    private final CommandDispatcher dispatcher;

    @Subscribe
    public void on(DiscMoveCompleted event) {
        log.info("[Device] 移盘完成: taskId={}, success={}", event.taskId(), event.success());
        if (event.success()) {
            dispatcher.dispatch(DiscMoveSucceededCommand.builder()
                    .taskId(TaskId.of(event.taskId()))
                    .discId(DiscId.of(event.discId()))
                    .driveId(DriveId.of(event.driveId()))
                    .build());
        } else {
            dispatcher.dispatch(DiscMoveFailedCommand.builder()
                    .taskId(TaskId.of(event.taskId()))
                    .discId(DiscId.of(event.discId()))
                    .driveId(DriveId.of(event.driveId()))
                    .errorCode(event.errorCode())
                    .errorReason(event.errorMessage())
                    .build());
        }
    }
}
