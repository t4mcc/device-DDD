package org.dxy.type.dto.device;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskResult {
    private Long taskId;
    private String taskType;
    private String state;
    private String step;
    private Long discId;
    private Long driveId;
    private String errorCode;
    private String errorReason;
}