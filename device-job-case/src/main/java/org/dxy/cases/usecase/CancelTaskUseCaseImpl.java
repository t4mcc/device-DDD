package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.CancelTaskUseCase;
import org.dxy.domain.command.task.CancelTaskCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.port.repository.TaskRepository;
import org.springframework.stereotype.Component;

/**
 * 取消任务：发布 TaskCancelled 事件；资源释放与执行权释放由 TaskTerminationPolicy 订阅处理。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CancelTaskUseCaseImpl implements CancelTaskUseCase {

    private final TaskRepository taskRepository;
    private final EventBus eventBus;

    @Override
    public void execute(CancelTaskCommand command) {
        Task task = taskRepository.getById(command.taskId());
        if (task != null) {
            task.cancel(command.reason());
            taskRepository.update(task);
            for (DomainEvent event : task.pullEvents()) {
                eventBus.post(event);
            }
        }
        log.info("[CancelTask] task cancelled | taskId={}", command.taskId().value());
    }
}
