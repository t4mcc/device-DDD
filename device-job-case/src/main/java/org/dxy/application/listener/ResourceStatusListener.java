package org.dxy.application.listener;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.out.ResourceCountPort;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.disc.DiscAllocatedEvent;
import org.dxy.domain.event.disc.DiscReturnedEvent;
import org.dxy.domain.event.drive.DriveLoadedDiscEvent;
import org.dxy.domain.event.drive.DriveOccupiedEvent;
import org.dxy.domain.event.drive.DriveReleasedEvent;
import org.springframework.stereotype.Component;

/**
 * 资源数量监听器。
 *
 * <p>监听资源状态事件，增量更新可用光盘 / 空闲光驱数量：
 * 分配 -1、归还/释放 +1。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ResourceStatusListener implements EventListener<DomainEvent> {

    private final ResourceCountPort resourceCountPort;

    @Override
    @Subscribe
    public void on(DomainEvent event) {
        if (event instanceof DiscAllocatedEvent) {
            resourceCountPort.decrementAvailableDisc();
        } else if (event instanceof DiscReturnedEvent) {
            resourceCountPort.incrementAvailableDisc();
        } else if (event instanceof DriveOccupiedEvent) {
            resourceCountPort.decrementIdleDrive();
        } else if (event instanceof DriveReleasedEvent) {
            resourceCountPort.incrementIdleDrive();
        }
        // DriveLoadedDiscEvent 不影响资源计数，资源计数由 DriveOccupiedEvent 控制
    }
}
