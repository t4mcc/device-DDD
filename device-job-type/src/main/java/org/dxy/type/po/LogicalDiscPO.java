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
@TableName("logical_disc")
public class LogicalDiscPO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 所属策略ID；不保存策略配置快照 */
    private Long strategyId;

    /** 逻辑盘真实容量（字节）。 */
    private Long capacityBytes;

    /** 已分配地址空间（字节，64 KiB 对齐）。 */
    private Long usedBytes;

    private Integer fileCount;

    private String status;

    private Long discId;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
