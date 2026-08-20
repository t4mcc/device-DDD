package org.dxy.application.process;

import com.google.common.eventbus.Subscribe;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandDispatcher;
import org.dxy.application.service.BurnProcessApplicationService;
import org.dxy.domain.command.burn.BurnDiscCommand;
import org.dxy.domain.command.burn.MoveDiscCommand;
import org.dxy.domain.command.burn.ReturnDiscCommand;
import org.dxy.domain.command.task.TaskCompletedCommand;
import org.dxy.domain.command.task.TaskStartedCommand;
import org.dxy.domain.event.disc.DiscReturnedToSlotEvent;
import org.dxy.domain.event.drive.DriveCompletedEvent;
import org.dxy.domain.event.drive.DriveLoadedEvent;
import org.dxy.domain.event.task.TaskCreatedEvent;
import org.dxy.domain.event.task.TaskFailedEvent;
import org.dxy.domain.model.aggregate.BurnProcess;
import org.dxy.domain.model.vo.id.ProcessId;
import org.dxy.domain.port.repository.BurnProcessRepository;
import org.dxy.type.constant.ProcessStatus;
import org.dxy.type.constant.TaskType;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class BurnProcessManager {

    private final BurnProcessApplicationService burnProcessApplicationService;
    private final BurnProcessRepository burnProcessRepository;
    private final CommandDispatcher dispatcher;

    public BurnProcessManager(BurnProcessApplicationService burnProcessApplicationService,
                               BurnProcessRepository burnProcessRepository,
                               CommandDispatcher dispatcher) {
        this.burnProcessApplicationService = burnProcessApplicationService;
        this.burnProcessRepository = burnProcessRepository;
        this.dispatcher = dispatcher;
    }

    @Subscribe
    public void on(TaskCreatedEvent event) {
        if (event.taskType() == TaskType.DEVICE_CONFIG) {
            return;
        }
        log.info("[BurnProcessManager] 流程启动 | taskId={}, type={}", event.taskId(), event.taskType());

        BurnProcess process = burnProcessApplicationService.startProcess();

        if (process.getStatus() == ProcessStatus.FAILED) {
            return;
        }

        if (event.taskType() == TaskType.CLEANUP) {
            return;
        }

        dispatcher.dispatch(TaskStartedCommand.builder()
                .taskId(event.taskId()).taskType(event.taskType()).build());
        dispatcher.dispatch(MoveDiscCommand.builder()
                .processId(process.getProcessId())
                .discId(process.getDiscId()).driveId(process.getDriveId()).build());
    }

    @Subscribe
    public void on(DriveLoadedEvent event) {
        if (event.taskId() == null) {
            return;
        }
        log.info("[BurnProcessManager] 光驱已装载 | taskId={}", event.taskId());

        ProcessId processId = findProcessIdByDiscId(event.discId());
        if (processId == null) return;

        dispatcher.dispatch(BurnDiscCommand.builder()
                .processId(processId)
                .discId(event.discId()).driveId(event.driveId()).build());
    }

    @Subscribe
    public void on(DriveCompletedEvent event) {
        if (event.taskId() == null) {
            return;
        }
        log.info("[BurnProcessManager] 刻录完成 | taskId={}", event.taskId());

        ProcessId processId = findProcessIdByDiscId(event.discId());
        if (processId == null) return;

        dispatcher.dispatch(ReturnDiscCommand.builder()
                .processId(processId)
                .discId(event.discId()).driveId(event.driveId()).build());
    }

    @Subscribe
    public void on(DiscReturnedToSlotEvent event) {
        log.info("[BurnProcessManager] 还盘完成，流程结束 | taskId={}", event.taskId());

        ProcessId processId = findProcessIdByDiscId(event.discId());
        if (processId == null) return;

        dispatcher.dispatch(TaskCompletedCommand.builder()
                .taskId(event.taskId()).taskType(event.taskType()).build());
    }

    @Subscribe
    public void on(TaskFailedEvent event) {
        log.info("[BurnProcessManager] 流程失败 | taskId={}", event.taskId());
    }

    private ProcessId findProcessIdByDiscId(org.dxy.domain.model.vo.id.DiscId discId) {
        BurnProcess process = burnProcessRepository.findByDiscId(discId);
        return process != null ? process.getProcessId() : null;
    }
}
