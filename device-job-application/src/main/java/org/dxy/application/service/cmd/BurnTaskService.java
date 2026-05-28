package org.dxy.application.service.cmd;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.service.DiscMoveDomainService;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BurnTaskService {
    private final DiscMoveDomainService discMoveDomainService;
    private final EventBus eventBus;

    public boolean startBurnTask(Task task) {
        boolean success = discMoveDomainService.tryAllocateResources(task);
        if (!success) {
            return false;
        }

        for (DomainEvent event : task.pullEvents()) {
            eventBus.post(event);
        }
        return true;
    }
}
