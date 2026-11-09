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

    /** 底层设备分配的光盘序列号 */
    private String serialNumber;

    /** 光盘型号（人工登记，容量由型号推导） */
    private String model;
    /** 已分配/已写入空间（字节） */
    private Long usedCapacity;
    /** 业务可用性：PENDING/AVAILABLE/DISABLED */
    private String availability;

    /** 归属盘匣（入库固化，归还目标） */
    private Long homeMagazineId;
    /** 归属盘匣内槽位 */
    private Integer homeSlotIndex;

    /** 当前位置类型：IN_MAGAZINE_SLOT / IN_DRIVE / CARRIED / UNKNOWN */
    private String currentType;
    private Long currentMagazineId;
    private Integer currentSlotIndex;
    private Long currentDriveId;

    private String status;

    private Long deviceId;

    private LocalDateTime updateTime;
}
