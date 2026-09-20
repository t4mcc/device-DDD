package org.dxy.infrastructure.converter;

import org.dxy.domain.model.entity.Policy;
import org.dxy.domain.model.vo.id.PolicyId;
import org.dxy.type.po.PolicyPO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface PolicyConverter {

    @Mapping(target = "id", source = "policyId", qualifiedByName = "fromPolicyId")
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    PolicyPO toPO(Policy policy);

    @Mapping(target = "policyId", source = "id", qualifiedByName = "toPolicyId")
    Policy toDomain(PolicyPO po);

    @Named("fromPolicyId")
    default Long fromPolicyId(PolicyId policyId) {
        return policyId == null ? null : policyId.value();
    }

    @Named("toPolicyId")
    default PolicyId toPolicyId(Long value) {
        return value == null ? null : PolicyId.builder().value(value).build();
    }
}
