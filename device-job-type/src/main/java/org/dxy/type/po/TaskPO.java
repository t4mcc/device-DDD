package org.dxy.type.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("task")
public class TaskPO extends BasePO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String taskType;

    /** 对外展示任务编码 */
    private String taskCode;

    /** 任务参数：带 type 的扁平 JSON */
    private String spec;

    private String status;

    /** 失败错误码，仅用于查询展示，不属于 Task 聚合 */
    private String errorCode;

    /** 失败原因，仅用于查询展示，不属于 Task 聚合 */
    private String errorReason;

}
