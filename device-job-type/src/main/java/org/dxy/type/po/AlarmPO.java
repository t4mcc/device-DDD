package org.dxy.type.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 告警写侧 PO（当前没有独立聚合，按写模型持久化）。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("alarm")
public class AlarmPO extends BasePO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String alarmType;

    private Long taskId;

    private String taskType;

    private Long deviceId;

    private String errorCode;

    private String errorMessage;

    private LocalDateTime raisedTime;

    private Integer acknowledged;

}
