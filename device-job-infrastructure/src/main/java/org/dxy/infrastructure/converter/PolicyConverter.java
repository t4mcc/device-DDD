package org.dxy.infrastructure.converter;

import org.dxy.domain.model.entity.Policy;
import org.dxy.domain.model.vo.id.PolicyId;
import org.dxy.type.constant.BurnMode;
import org.dxy.type.constant.DiscType;
import org.dxy.type.po.PolicyPO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface PolicyConverter {

    @Mapping(target = "id", source = "policyId", qualifiedByName = "fromPolicyId")
    @Mapping(target = "discType", source = "discType", qualifiedByName = "fromDiscType")
    @Mapping(target = "burnMode", source = "burnMode", qualifiedByName = "fromBurnMode")
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    PolicyPO toPO(Policy policy);

    @Mapping(target = "policyId", source = "id", qualifiedByName = "toPolicyId")
    @Mapping(target = "discType", source = "discType", qualifiedByName = "toDiscType")
    @Mapping(target = "burnMode", source = "burnMode", qualifiedByName = "toBurnMode")
    Policy toDomain(PolicyPO po);

    @Named("fromPolicyId")
    default Long fromPolicyId(PolicyId policyId) {
        return policyId == null ? null : policyId.value();
    }

    @Named("toPolicyId")
    default PolicyId toPolicyId(Long value) {
        return value == null ? null : PolicyId.of(value);
    }

    @Named("fromDiscType")
    default String fromDiscType(DiscType discType) {
        return discType == null ? null : discType.name();
    }

    @Named("toDiscType")
    default DiscType toDiscType(String value) {
        return value == null ? null : DiscType.valueOf(value);
    }

    @Named("fromBurnMode")
    default String fromBurnMode(BurnMode burnMode) {
        return burnMode == null ? null : burnMode.name();
    }

    @Named("toBurnMode")
    default BurnMode toBurnMode(String value) {
        return value == null ? null : BurnMode.valueOf(value);
    }
}
