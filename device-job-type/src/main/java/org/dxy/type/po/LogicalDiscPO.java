package org.dxy.type.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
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
@TableName("logical_disc")
public class LogicalDiscPO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 策略快照 */
    private Long strategyId;
    private Long deviceId;
    private String discModel;
    private String burnMode;
    private String cleanMode;
    private String migrateReturnMode;

    private Long capacityBytes;

    private Long usedBytes;

    private Integer fileCount;

    private String status;

    private Long discId;

    private Long burnTaskId;

    private String errorCode;

    private String errorReason;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
