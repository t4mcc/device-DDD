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
@TableName("alarm_view")
public class AlarmViewPO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String alarmType;

    private Long taskId;

    private String taskType;

    private Long deviceId;

    private String errorCode;

    private String errorMessage;

    private LocalDateTime raisedTime;

    private Boolean acknowledged;
}
