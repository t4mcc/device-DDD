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
@TableName("process")
public class ProcessPO {

    @TableId(type = IdType.INPUT)
    private Long id;

    private Long taskId;

    private String processType;

    /** 流程参数：带 type 的扁平 JSON */
    private String spec;

    private String status;

    private Integer attemptCount;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
