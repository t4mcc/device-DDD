package org.dxy.infrastructure.ws;

import org.dxy.domain.event.device.DeviceRegisteredEvent;
import org.dxy.domain.event.device.DrumRotatedEvent;
import org.dxy.domain.event.robot.RobotStateChangedEvent;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.infrastructure.service.DeviceStatusQueryService;
import org.dxy.type.constant.RobotStatus;
import org.dxy.type.vo.DeviceStatusVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 事件推送与快照合并：事件逐条立即推送；150ms 窗口内合并为一次快照；无法定位设备时广播给全部订阅者。
 */
class DeviceEventStreamPublisherTest {

    private final DeviceIdResolver resolver = mock(DeviceIdResolver.class);
    private final DeviceSubscriptionRegistry registry = mock(DeviceSubscriptionRegistry.class);
    private final DeviceStreamSender sender = mock(DeviceStreamSender.class);
    private final DeviceStatusQueryService queryService = mock(DeviceStatusQueryService.class);
    private final DeviceEventStreamPublisher publisher =
            new DeviceEventStreamPublisher(new DeviceEventMapper(mock(MagazineRepository.class)),
                    resolver, registry, sender, queryService, new DeviceStreamSequence());

    @AfterEach
    void tearDown() {
        publisher.shutdown();
    }

    private DrumRotatedEvent drumRotated(int from, int to) {
        return DrumRotatedEvent.builder()
                .deviceId(DeviceId.builder().value(1L).build())
                .fromColumn(from)
                .toColumn(to)
                .rotatedTime(LocalDateTime.now())
                .build();
    }

    @Test
    void 设备事件逐条推送并在窗口后合并为一次快照() throws InterruptedException {
        when(resolver.resolve(any(), any(), any())).thenReturn(1L);
        when(queryService.getStatus(1L)).thenReturn(DeviceStatusVO.builder().deviceId(1L).build());

        publisher.on(drumRotated(0, 1));
        publisher.on(drumRotated(1, 2));

        verify(sender, times(2)).broadcastEvent(eq(1L), anyLong(), any());
        // 合并窗口结束后仅一次快照（先等待异步推送发生，再确认未重复推送）
        verify(sender, timeout(2000)).broadcastSnapshot(eq(1L), anyLong(), any());
        Thread.sleep(300);
        verify(sender, times(1)).broadcastSnapshot(eq(1L), anyLong(), any());
    }

    @Test
    void 无法定位设备时广播给全部订阅会话() {
        when(resolver.resolve(any(), any(), any())).thenReturn(null);
        when(registry.subscribedDeviceIds()).thenReturn(Set.of(1L, 2L));
        when(queryService.getStatus(anyLong())).thenReturn(DeviceStatusVO.builder().deviceId(1L).build());

        publisher.on(RobotStateChangedEvent.builder()
                .deviceId(DeviceId.builder().value(1L).build())
                .oldStatus(RobotStatus.IDLE)
                .newStatus(RobotStatus.MOVING)
                .target(org.dxy.domain.model.vo.CarryTarget.home())
                .build());

        verify(sender, times(1)).broadcastEvent(eq(1L), anyLong(), any());
        verify(sender, times(1)).broadcastEvent(eq(2L), anyLong(), any());
    }

    @Test
    void 未映射事件不推送() {
        publisher.on(DeviceRegisteredEvent.builder()
                .deviceId(DeviceId.builder().value(1L).build())
                .ip("127.0.0.1")
                .port(9000)
                .model(org.dxy.domain.model.vo.DeviceModel.CDL_600)
                .build());

        verify(sender, never()).broadcastEvent(anyLong(), anyLong(), any());
        verify(sender, never()).broadcastSnapshot(anyLong(), anyLong(), any());
    }

    @Test
    void 无订阅者时不推送() {
        when(resolver.resolve(any(), any(), any())).thenReturn(null);
        when(registry.subscribedDeviceIds()).thenReturn(Set.of());

        publisher.on(RobotStateChangedEvent.builder()
                .deviceId(DeviceId.builder().value(1L).build())
                .oldStatus(RobotStatus.IDLE)
                .newStatus(RobotStatus.MOVING)
                .target(org.dxy.domain.model.vo.CarryTarget.home())
                .build());

        verify(sender, never()).broadcastEvent(anyLong(), anyLong(), any());
    }
}
