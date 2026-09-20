package org.dxy.cases.listener;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.out.ResourceCountPort;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.disc.DiscAssignedEvent;
import org.dxy.domain.event.disc.DiscReturnedEvent;
import org.dxy.domain.event.drive.DriveOccupiedEvent;
import org.dxy.domain.event.drive.DriveReleasedEvent;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ResourceStatusListener implements EventListener<DomainEvent> {

    private final ResourceCountPort resourceCountPort;

    @Override
    @Subscribe
    public void on(DomainEvent event) {
        if (event instanceof DiscAssignedEvent) {
            resourceCountPort.decrementAvailableDisc();
        } else if (event instanceof DiscReturnedEvent) {
            resourceCountPort.incrementAvailableDisc();
        } else if (event instanceof DriveOccupiedEvent) {
            resourceCountPort.decrementIdleDrive();
        } else if (event instanceof DriveReleasedEvent) {
            resourceCountPort.incrementIdleDrive();
        }
    }
}
