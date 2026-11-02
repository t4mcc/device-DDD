package org.dxy.infrastructure.adapter;

import org.dxy.domain.port.repository.IdGenerator;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

/**
 * ID 生成器：单调递增序列
 */
@Component
public class HutoolIdGeneratorImpl implements IdGenerator {

    private final AtomicLong sequence = new AtomicLong(System.currentTimeMillis() * 1000);

    @Override
    public Long generateId() {
        return sequence.incrementAndGet();
    }
}
