package org.dxy.domain.port.repository;

import org.dxy.domain.model.entity.Policy;
import org.dxy.domain.model.vo.id.PolicyId;

public interface PolicyRepository {

    Policy getById(PolicyId policyId);

    void save(Policy policy);

    void update(Policy policy);
}
