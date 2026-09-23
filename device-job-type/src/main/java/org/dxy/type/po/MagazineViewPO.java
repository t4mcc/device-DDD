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
@TableName("magazine_view")
public class MagazineViewPO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long magazineId;

    private Integer columnNo;

    private Integer layerNo;

    private String openState;

    private String slots;

    private LocalDateTime updateTime;
}
