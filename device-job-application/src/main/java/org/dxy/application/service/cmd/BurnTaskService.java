package org.dxy.application.service.cmd;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import org.dxy.application.saga.event.ResourcesAllocatedEvent;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.ResourceAllocation;
import org.dxy.domain.service.DiscMoveDomainService;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BurnTaskService {
    private final DiscMoveDomainService discMoveDomainService;
    private final EventBus eventBus;

    public boolean startBurnTask(Task task) {
        ResourceAllocation resources = discMoveDomainService.allocate(task.getTaskId());
        if (resources == null) {
            return false;
        }

        eventBus.post(ResourcesAllocatedEvent.builder()
                .taskId(task.getTaskId())
                .discId(resources.discId())
                .driveId(resources.driveId())
                .taskType(task.getTaskType())
                .build());
        return true;
    }
}
