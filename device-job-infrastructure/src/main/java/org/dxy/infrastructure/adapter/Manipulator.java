package org.dxy.infrastructure.adapter;

import org.dxy.domain.constant.Capability;
import org.dxy.domain.constant.ResourceStatus;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.JobContext;
import org.dxy.domain.port.SchedulableResource;

import java.util.Set;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/18 17:56
 */
public class Manipulator implements SchedulableResource {
    private final Long id;
    private ResourceStatus status = ResourceStatus.IDLE;

    public Manipulator(Long id) {
        this.id = id;
    }

    @Override public Long getId() { return id; }
    @Override public Set<Capability> getCapabilities() { return Set.of(Capability.MANIPULATE); }
    @Override public ResourceStatus getStatus() { return status; }
    @Override public void setStatus(ResourceStatus status) { this.status = status; }

    @Override
    public boolean supports(Capability capability) {
        return false;
    }

    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public boolean tryAcquire(JobContext job) {
        return false;
    }

    @Override
    public void release(JobContext job) {

    }

    @Override
    public void onEvent(DomainEvent event) {

    }
}
