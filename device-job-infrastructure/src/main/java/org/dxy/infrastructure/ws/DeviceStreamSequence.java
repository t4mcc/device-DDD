package org.dxy.infrastructure.ws;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 按设备维护实时流单调序号。
 */
@Component
public class DeviceStreamSequence {

    private final Map<Long, AtomicLong> sequences = new ConcurrentHashMap<>();

    public long next(long deviceId) {
        return sequences.computeIfAbsent(deviceId, id -> new AtomicLong()).incrementAndGet();
    }

    public long current(long deviceId) {
        AtomicLong sequence = sequences.get(deviceId);
        return sequence == null ? 0 : sequence.get();
    }
}
