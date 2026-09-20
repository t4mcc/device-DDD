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
@TableName("device_position_view")
public class DevicePositionViewPO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long deviceId;

    private Long driveId;

    private String driveCode;

    private String oldStatus;

    private String newStatus;

    private LocalDateTime changedTime;
}
