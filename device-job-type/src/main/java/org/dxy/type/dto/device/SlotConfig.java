package org.dxy.type.dto.device;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SlotConfig {
    private String resourceCode;
    private String magazineCode;
    private Integer index;
    private String status;
    private String loadedDiscCode;
    private String errorCode;
    private String errorMessage;
}
