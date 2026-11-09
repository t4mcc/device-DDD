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
@TableName("operation_strategy")
public class OperationStrategyPO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 所属文件桶；与文件桶 1:1 */
    private Long bucketId;
    private Long deviceId;
    private String discModel;
    private String burnMode;
    private String burnCron;
    private LocalDateTime burnNextRunAt;
    private String cleanMode;
    private String cleanCron;
    private LocalDateTime cleanNextRunAt;
    private String migrateReturnMode;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
