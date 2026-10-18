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
@TableName("task")
public class TaskPO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String taskType;

    private Long discId;

    private Long driveId;

    /** 执行设备 */
    private Long deviceId;

    /** 执行机械手 */
    private Long robotId;

    private Integer targetColumn;
    private Integer targetLayer;
    private Integer targetSlot;
    private Integer targetDiscIndex;

    private String status;

    private String errorCode;

    private String errorReason;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
