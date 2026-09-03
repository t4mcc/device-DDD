package org.dxy.type.po;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("transport_job")
public class TransportJobPO {

    private Long id;

    private String jobType;

    private String status;

    private Long discId;

    private String sourceType;

    private Long sourceResourceId;

    private String targetType;

    private Long targetResourceId;

    private Integer retryCount;

    private Integer maxRetries;

    private Long correlationId;

    private String errorCode;

    private String errorMessage;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
