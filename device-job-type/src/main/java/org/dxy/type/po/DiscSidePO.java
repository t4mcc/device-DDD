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
@TableName("disc_side")
public class DiscSidePO extends BasePO {

    @TableId(type = IdType.INPUT)
    private Long id;

    /** 所属物理光盘 */
    private Long discId;

    /** A / B 面 */
    private String side;

    /** 单面标称容量（字节） */
    private Long capacity;

    /** 单面实际可写容量（字节） */
    private Long usableCapacity;

    /** 已使用容量（字节） */
    private Long usedCapacity;

    /** UNUSED / WRITING / FULL / CLOSED / ABNORMAL */
    private String status;

    /** 是否被禁用 */
    private Boolean disabled;
}
