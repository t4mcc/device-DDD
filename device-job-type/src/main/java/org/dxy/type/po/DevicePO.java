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
@TableName("device")
public class DevicePO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String ip;

    private Integer port;

    private String status;

    private String drumStatus;

    private Integer currentColumn;

    private Long lockOwnerTaskId;

    private Integer columns;

    private Integer layers;

    private Integer magazines;

    private Integer slotsPerMagazine;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
