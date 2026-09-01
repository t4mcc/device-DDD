package org.dxy.infrastructure.converter;

import org.dxy.domain.model.entity.Policy;
import org.dxy.domain.model.vo.id.PolicyId;
import org.dxy.type.constant.BurnMode;
import org.dxy.type.constant.DiscType;
import org.dxy.type.po.PolicyPO;
import org.mapstruct.Mapper;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface PolicyMapper {

    default PolicyPO toPO(Policy policy) {
        if (policy == null) return null;
        return PolicyPO.builder()
                .id(policy.getPolicyId() != null ? policy.getPolicyId().value() : null)
                .returnAfterMigrate(policy.isReturnAfterMigrate())
                .discType(policy.getDiscType() != null ? policy.getDiscType().name() : null)
                .burnMode(policy.getBurnMode() != null ? policy.getBurnMode().name() : null)
                .build();
    }

    default Policy toDomain(PolicyPO po) {
        if (po == null) return null;
        return Policy.builder()
                .policyId(po.getId() != null ? PolicyId.of(po.getId()) : null)
                .returnAfterMigrate(po.getReturnAfterMigrate() != null ? po.getReturnAfterMigrate() : false)
                .discType(po.getDiscType() != null ? DiscType.valueOf(po.getDiscType()) : null)
                .burnMode(po.getBurnMode() != null ? BurnMode.valueOf(po.getBurnMode()) : null)
                .build();
    }
}
