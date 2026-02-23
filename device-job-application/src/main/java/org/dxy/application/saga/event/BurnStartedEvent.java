package org.dxy.application.saga.event;

public record BurnStartedEvent(
        Long sagaId
) implements SagaEvent {

}
