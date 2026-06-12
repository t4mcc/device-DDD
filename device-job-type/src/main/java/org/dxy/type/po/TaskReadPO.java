package org.dxy.type.po;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("task_read")
public class TaskReadPO {

    private Long id;

    private Long taskGroupId;

    private Long parentId;

    private String taskName;

    private String taskType;

    private String stepCode;

    private String status;

    private String errorMessage;

    private Long deviceId;

    private Long discId;

    private Long driveId;

    private Long robotId;

    private Integer level;

    private Integer sortOrder;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
