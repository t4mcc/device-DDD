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
@TableName("process_record")
public class ProcessRecordPO {

    @TableId(type = IdType.INPUT)
    private Long id;

    private Long taskId;

    private String processType;

    private String status;

    private Long discId;

    private Long driveId;

    private Long logicalDiscId;

    private Long deviceId;

    private String sourceLocation;

    private String targetLocation;

    private String side;

    private Integer attemptCount;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
