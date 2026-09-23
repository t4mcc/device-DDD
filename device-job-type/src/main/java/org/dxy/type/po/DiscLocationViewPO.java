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
@TableName("disc_location_view")
public class DiscLocationViewPO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long discId;

    private String discCode;

    private String status;

    private Long deviceId;

    private String currentLocation;

    private Long currentDriveId;

    private LocalDateTime updateTime;
}
