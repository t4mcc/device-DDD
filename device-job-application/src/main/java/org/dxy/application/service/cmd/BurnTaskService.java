package org.dxy.application.service.cmd;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.service.DiscMoveDomainService;
import org.springframework.stereotype.Service;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/4/7 21:26
 */
@Service
@RequiredArgsConstructor
public class BurnTaskService {
    private final DiscMoveDomainService discMoveDomainService;
    private final EventBus eventBus;

    public void startBurnTask(Task task) {
        boolean success = discMoveDomainService.tryAllocateResources(task);
        if (!success) {
            waitingQueue.push(task.getId()); //
            return;
        }

        eventBus.post();



    }
}
