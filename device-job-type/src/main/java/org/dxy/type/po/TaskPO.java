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

    private Long magazineId;

    private Long discId;

    private Long driveId;

    /** 执行设备 */
    private Long deviceId;

    private Integer targetColumn;
    private Integer targetLayer;
    private Integer targetSlot;
    private Integer targetDiscIndex;

    private String status;

    private String errorCode;

    private String errorReason;

    /** 创建请求幂等键 */
    private String requestId;

    /** 逻辑盘ID（仅自动逻辑盘刻录） */
    private Long logicalDiscId;

    /** 文件ID列表，逗号分隔（仅清理任务） */
    private String fileIds;

    /** 回迁还盘模式（仅 MIGRATE） */
    private String migrateReturnMode;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
