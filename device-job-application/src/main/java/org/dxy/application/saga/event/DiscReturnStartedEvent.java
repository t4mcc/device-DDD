package org.dxy.application.saga.event;

public record DiscReturnStartedEvent(
        Long sagaId
) implements SagaEvent{
}
