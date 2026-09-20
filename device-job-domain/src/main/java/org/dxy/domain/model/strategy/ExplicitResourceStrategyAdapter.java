package org.dxy.domain.model.strategy;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

@RequiredArgsConstructor
public class ExplicitResourceStrategyAdapter implements ResourceAllocationStrategy {

    private final ExplicitResourcePolicy policy;

    @Override
    public AllocationResult allocate(Task task, AllocationCommand command) {
        return policy.allocate(task, command.discId(), command.driveId());
    }
}
