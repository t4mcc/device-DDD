package org.dxy.domain.model.strategy;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StrategyFactory {

    private final ExplicitResourcePolicy explicitResourcePolicy;
    private final ResourceDiscoveryPolicy resourceDiscoveryPolicy;

    public ResourceAllocationStrategy getStrategy(DiscId discId, DriveId driveId) {
        if (discId != null || driveId != null) {
            return new ExplicitResourceStrategyAdapter(explicitResourcePolicy);
        } else {
            return new ResourceDiscoveryStrategyAdapter(resourceDiscoveryPolicy);
        }
    }
}
