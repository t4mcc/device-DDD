package org.dxy.domain.model.compensation;

import org.dxy.domain.model.aggregate.Task;

public interface Compensation {
    void compensate(Task task);
}