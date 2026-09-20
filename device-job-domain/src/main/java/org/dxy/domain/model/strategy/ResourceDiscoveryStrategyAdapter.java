package org.dxy.domain.model.strategy;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Task;

@RequiredArgsConstructor
public class ResourceDiscoveryStrategyAdapter implements ResourceAllocationStrategy {

    private final ResourceDiscoveryPolicy policy;

    @Override
    public AllocationResult allocate(Task task, AllocationCommand command) {
        return policy.discover(task);
    }
}
