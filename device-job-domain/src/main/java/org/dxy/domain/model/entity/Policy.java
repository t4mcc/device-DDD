package org.dxy.domain.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.model.vo.id.PolicyId;

@Getter
@Builder
@AllArgsConstructor
public class Policy {

    private PolicyId policyId;
    private boolean returnAfterMigrate;
    private String discType;
    private String burnMode;
}
