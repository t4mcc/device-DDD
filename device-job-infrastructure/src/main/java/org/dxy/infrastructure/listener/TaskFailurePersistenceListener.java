package org.dxy.infrastructure.listener;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import org.dxy.cases.listener.EventListener;
import org.dxy.cases.port.out.TaskFailureStore;
import org.dxy.domain.event.task.TaskFailedEvent;
import org.springframework.stereotype.Component;

/** 将任务失败事件写入 task 表的读模型字段。 */
@Component
@RequiredArgsConstructor
public class TaskFailurePersistenceListener implements EventListener<TaskFailedEvent> {

    private final TaskFailureStore taskFailureStore;

    @Override
    @Subscribe
    public void on(TaskFailedEvent event) {
        taskFailureStore.save(event.taskId(), event.errorCode(), event.errorReason());
    }
}
