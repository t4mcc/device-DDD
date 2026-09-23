package org.dxy.infrastructure.adapter;

import org.dxy.domain.port.repository.IdGenerator;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

@Component
public class HutoolIdGenerator implements IdGenerator {

    private final AtomicLong sequence = new AtomicLong(System.currentTimeMillis() * 1000);

    @Override
    public Long generateId() {
        return sequence.incrementAndGet();
    }
}
