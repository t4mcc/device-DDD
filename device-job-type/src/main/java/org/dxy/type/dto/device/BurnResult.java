package org.dxy.type.dto.device;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BurnResult {
    private Long burnId;
    private String step;
    private String status;
    private Long discId;
    private Long driveId;
    private String errorCode;
    private String errorReason;
}
