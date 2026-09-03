package org.dxy.type.po;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("disc")
public class DiscPO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 所属设备ID */
    private Long deviceId;

    /** 所属盘匣ID */
    private Long magazineId;

    /** 光盘编号 */
    private String discNo;

    /** 光盘类型（DVD/Blu-ray/CD） */
    private String discType;

    /** 容量 */
    private String capacity;

    /** 是否可写 0-只读 1-可写 */
    private Integer writable;

    /** 状态 */
    private String status;

    /** 当前所在光驱ID */
    private Long currentDriveId;

    /** 创建人 */
    @TableField(fill = FieldFill.INSERT)
    private String createBy;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新人 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 逻辑删除 */
    @TableLogic
    @TableField(fill = FieldFill.INSERT)
    private Integer deleted;
}
