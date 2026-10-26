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
@TableName("magazine")
public class MagazinePO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long deviceId;

    private Integer columnNo;

    private Integer layerNo;

    private Integer magazineNo;

    private String openState;

    /** 槽位占用序列化："slotIndex:discId,slotIndex:discId" */
    private String slots;

    private LocalDateTime updateTime;
}
