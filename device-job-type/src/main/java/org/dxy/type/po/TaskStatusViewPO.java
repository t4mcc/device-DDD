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
@TableName("task_status_view")
public class TaskStatusViewPO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long taskId;

    private String taskType;

    private Long discId;

    private Long driveId;

    private String businessSource;

    private String status;

    private String currentStep;

    private String result;

    private String robotActions;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
