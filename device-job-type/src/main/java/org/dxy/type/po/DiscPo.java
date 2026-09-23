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
@TableName("disc")
public class DiscPO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String discCode;

    private Integer homeColumn;
    private Integer homeLayer;
    private Integer homeSlot;
    private Integer homeDiscIndex;

    private String status;

    private Integer curColumn;
    private Integer curLayer;
    private Integer curSlot;
    private Integer curDiscIndex;

    private Long currentDriveId;

    private Long deviceId;

    private LocalDateTime updateTime;
}
