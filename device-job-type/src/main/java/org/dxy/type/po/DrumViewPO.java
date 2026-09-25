package org.dxy.type.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 转筒台账读模型（转筒是 Device 内部机构，读模型独立于聚合）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("drum_view")
public class DrumViewPO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long deviceId;

    private String drumStatus;

    private Integer currentColumn;

    private Integer columnCount;

    private LocalDateTime updateTime;
}
