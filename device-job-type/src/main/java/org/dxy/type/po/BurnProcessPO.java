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
@TableName("burn_process")
public class BurnProcessPO {

    private Long id;

    private String currentStep;

    private String status;

    private Long discId;

    private Long driveId;

    private String errorCode;

    private String errorReason;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
