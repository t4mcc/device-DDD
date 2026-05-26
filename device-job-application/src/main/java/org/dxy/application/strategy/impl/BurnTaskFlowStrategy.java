package org.dxy.application.strategy.impl;

import org.dxy.application.strategy.TaskFlowStrategy;
import org.dxy.domain.command.Command;
import org.dxy.domain.command.burn.*;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.burn.*;
import org.springframework.stereotype.Component;

@Component
public class BurnTaskFlowStrategy implements TaskFlowStrategy {

    @Override
    public Command nextStep(DomainEvent event) {
        if (event instanceof ResourcesAllocatedEvent e) {
            return afterResourcesAllocated(e);
        }
        if (event instanceof DiscMoveSucceededEvent e) {
            return afterDiscMoveSucceeded(e);
        }
        if (event instanceof BurnSucceededEvent e) {
            return afterBurnSucceeded(e);
        }
        if (event instanceof MigrateSucceededEvent e) {
            return afterMigrateSucceeded(e);
        }
        return null;
    }

    private Command afterResourcesAllocated(ResourcesAllocatedEvent e) {
        return switch (e.taskType()) {
            case CLEANUP -> CleanStartedCommand.builder()
                    .taskId(e.taskId()).discId(e.discId()).driveId(e.driveId()).build();
            default -> DiscMoveStartedCommand.builder()
                    .taskId(e.taskId()).discId(e.discId()).driveId(e.driveId()).build();
        };
    }

    private Command afterDiscMoveSucceeded(DiscMoveSucceededEvent e) {
        return switch (e.taskType()) {
            default -> BurnStartedCommand.builder()
                    .taskId(e.taskId()).discId(e.discId()).driveId(e.driveId()).build();
        };
    }

    private Command afterBurnSucceeded(BurnSucceededEvent e) {
        return switch (e.taskType()) {
            case MIGRATE -> MigrateStartedCommand.builder()
                    .taskId(e.taskId()).discId(e.discId()).driveId(e.driveId()).build();
            default -> DiscReturnStartedCommand.builder()
                    .taskId(e.taskId()).discId(e.discId()).driveId(e.driveId()).build();
        };
    }

    private Command afterMigrateSucceeded(MigrateSucceededEvent e) {
        return DiscReturnStartedCommand.builder()
                .taskId(e.taskId()).discId(e.discId()).driveId(e.driveId()).build();
    }
}
