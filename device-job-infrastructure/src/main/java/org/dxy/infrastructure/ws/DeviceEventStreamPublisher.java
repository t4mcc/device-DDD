package org.dxy.infrastructure.ws;

import com.google.common.eventbus.Subscribe;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.domain.event.DomainEvent;
import org.dxy.infrastructure.service.DeviceStatusQueryService;
import org.dxy.type.vo.DeviceStatusVO;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 设备运动事件 → WebSocket 推送。
 * <ol>
 *   <li>订阅 Guava EventBus，把领域事件逐条立即推成 {@code event} 报文；</li>
 *   <li>把设备标记为 dirty，150ms 窗口后合并推送一次 {@code snapshot}（窗口内多次变化只推最新）。</li>
 * </ol>
 * <p>事件无法解析出 deviceId（robot/magazine 类事件）时，回退为推给全部已订阅会话
 * —— 当前单设备部署下无泄漏风险，扩展多设备时需给这些事件补 deviceId。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceEventStreamPublisher implements EventListener<DomainEvent> {

    private static final long COALESCE_WINDOW_MS = 150;

    private final DeviceEventMapper mapper;
    private final DeviceIdResolver deviceIdResolver;
    private final DeviceSubscriptionRegistry registry;
    private final DeviceStreamSender sender;
    private final DeviceStatusQueryService queryService;
    private final DeviceStreamSequence sequence;

    private final ScheduledExecutorService coalesceScheduler =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "device-ws-coalesce");
                t.setDaemon(true);
                return t;
            });
    /** 待生成快照的设备 */
    private final Set<Long> dirtyDevices = ConcurrentHashMap.newKeySet();
    /** 已排程的设备（合并窗口内不重复排程） */
    private final Set<Long> scheduledDevices = ConcurrentHashMap.newKeySet();

    @Subscribe
    @Override
    public void on(DomainEvent event) {
        MappedDeviceEvent mapped = mapper.map(event);
        if (mapped == null) {
            return;
        }
        // 优先用事件自带的 deviceId；机械手/盘匣等事件没有设备上下文时，用光盘/光驱反查所属设备
        Long deviceId = deviceIdResolver.resolve(mapped.deviceId(), mapped.discId(), mapped.driveId());
        if (deviceId != null) {
            log.debug("[WS] 事件推送 | event={}, deviceId={}", mapped.event(), deviceId);
            push(deviceId, mapped);
            return;
        }
        // 回退：推给全部已订阅会话
        Set<Long> subscribed = registry.subscribedDeviceIds();
        if (subscribed.isEmpty()) {
            log.debug("[WS] 无订阅会话，跳过事件 | event={}", mapped.event());
            return;
        }
        log.debug("[WS] 未解析到设备，广播全部订阅会话 | event={}, subscribers={}",
                mapped.event(), subscribed);
        subscribed.forEach(id -> push(id, mapped));
    }

    private void push(Long deviceId, MappedDeviceEvent mapped) {
        try {
            sender.broadcastEvent(deviceId, sequence.next(deviceId), mapped);
            markDirty(deviceId);
        } catch (Exception e) {
            log.warn("[WS] 事件推送失败 | deviceId={}, event={}, err={}", deviceId, mapped.event(), e.getMessage());
        }
    }

    private void markDirty(long deviceId) {
        dirtyDevices.add(deviceId);
        if (scheduledDevices.add(deviceId)) {
            coalesceScheduler.schedule(() -> flush(deviceId), COALESCE_WINDOW_MS, TimeUnit.MILLISECONDS);
        }
    }

    private void flush(long deviceId) {
        scheduledDevices.remove(deviceId);
        dirtyDevices.remove(deviceId);
        try {
            DeviceStatusVO status = queryService.getStatus(deviceId);
            if (status != null) {
                sender.broadcastSnapshot(deviceId, sequence.current(deviceId), status);
            }
        } catch (Exception e) {
            log.warn("[WS] 快照推送失败 | deviceId={}, err={}", deviceId, e.getMessage());
        }
    }

    @PreDestroy
    void shutdown() {
        coalesceScheduler.shutdownNow();
    }
}
