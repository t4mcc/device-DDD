package org.dxy.domain.model.strategy;

import org.dxy.domain.model.aggregate.Task;

public interface ResourceAllocationStrategy {
    AllocationResult allocate(Task task, AllocationCommand command);
}