package org.dxy.application.strategy;

import org.dxy.domain.command.Command;
import org.dxy.domain.event.DomainEvent;

public interface TaskFlowStrategy {

    Command nextStep(DomainEvent completedEvent);
}
