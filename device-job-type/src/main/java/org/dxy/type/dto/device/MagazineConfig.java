package org.dxy.type.dto.device;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MagazineConfig {
    private String resourceCode;
    private Integer index;
    private String status;
    private String errorCode;
    private String errorMessage;
}
