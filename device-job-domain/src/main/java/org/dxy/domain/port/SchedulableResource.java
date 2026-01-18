package org.dxy.domain.port;

import org.dxy.domain.constant.Capability;
import org.dxy.domain.constant.ResourceStatus;

import java.util.Set;

public interface SchedulableResource {
    Long getId();
    Set<Capability> getCapabilities();
    ResourceStatus getStatus();
    void setStatus(ResourceStatus status);
}
