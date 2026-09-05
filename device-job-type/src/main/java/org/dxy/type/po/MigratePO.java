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
@TableName("migrate_process")
public class MigratePO {

    private Long id;

    private Long policyId;

    private String currentStep;

    private String status;

    private Long discId;

    private Long driveId;

    private String errorCode;

    private String errorReason;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
