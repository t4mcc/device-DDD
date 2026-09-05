package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.entity.Policy;
import org.dxy.domain.model.vo.id.PolicyId;
import org.dxy.domain.port.repository.PolicyRepository;
import org.dxy.infrastructure.converter.PolicyConverter;
import org.dxy.infrastructure.dao.service.PolicyService;
import org.dxy.type.po.PolicyPO;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PolicyRepositoryImpl implements PolicyRepository {

    private final PolicyService policyService;
    private final PolicyConverter policyConverter;

    @Override
    public Policy getById(PolicyId policyId) {
        PolicyPO po = policyService.getById(policyId.value());
        return policyConverter.toDomain(po);
    }

    @Override
    public void save(Policy policy) {
        PolicyPO po = policyConverter.toPO(policy);
        policyService.save(po);
    }

    @Override
    public void update(Policy policy) {
        PolicyPO po = policyConverter.toPO(policy);
        policyService.updateById(po);
    }
}
