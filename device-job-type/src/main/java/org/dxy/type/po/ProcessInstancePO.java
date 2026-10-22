package org.dxy.type.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Process Manager 流程实例表（重启恢复用）。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("process_instance")
public class ProcessInstancePO {

    @TableId(type = IdType.INPUT)
    private Long processId;

    private String definitionKey;
    private String currentState;
    private String inFlightAction;
    private String status;
    private String contextJson;
    private String compensationLogJson;
    private Integer retryCount;
    private Integer maxRetries;
    private Boolean cancelRequested;
    private String lastError;
    private LocalDateTime lastProgressAt;
    private LocalDateTime deadline;
    private LocalDateTime updateTime;
}
