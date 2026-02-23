package org.dxy.application.saga.event;

public record SagaEnvelope<T>(
        Long sagaId,
        T payload
) {}
