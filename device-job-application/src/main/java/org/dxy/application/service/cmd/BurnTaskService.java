package org.dxy.application.service.cmd;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.BurnTask;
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

    public void startBurnTask(BurnTask burnTask) {
        boolean success = discMoveDomainService.tryAllocateResources(burnTask);
        if (!success) {
            waitingQueue.push(task.getId()); //
            return;
        }

        eventBus.post();



    }
}
