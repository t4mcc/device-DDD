package org.dxy.infrastructure;

import org.dxy.domain.constant.Capability;
import org.dxy.domain.constant.ResourceStatus;
import org.dxy.domain.port.SchedulableResource;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/18 17:58
 */
public class SchedulerPool {
    private final Map<Long, SchedulableResource> resources = new ConcurrentHashMap<>();

    /**
     * 添加资源到资源池
     */
    public void addResource(SchedulableResource resource) {
        resources.put(resource.getId(), resource);
        System.out.printf("资源添加：ID=%d，能力=%s，状态=%s%n", resource.getId(), resource.getCapabilities(), resource.getStatus());
    }

    /**
     * 根据能力查找可用（IDLE）资源
     */
    public Optional<SchedulableResource> findAvailableByCapability(Capability capability) {
        return resources.values().stream()
                .filter(r -> r.getCapabilities().contains(capability))
                .filter(r -> r.getStatus() == ResourceStatus.IDLE)
                .findFirst();
    }

    /**
     * 打印资源池所有资源状态
     */
    public void printStatus() {
        System.out.println("=== SchedulerPool 资源状态 ===");
        resources.values().forEach(r -> {
            System.out.printf("资源ID: %d, 能力: %s, 状态: %s%n",
                    r.getId(),
                    r.getCapabilities(),
                    r.getStatus());
        });
    }

}
