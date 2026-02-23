package org.dxy.application.saga.event;

public record DiscMoveStartedEvent(
        Long sagaId
) implements SagaEvent{
}
