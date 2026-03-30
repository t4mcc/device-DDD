package org.dxy.domain.model.aggregate;

import org.dxy.domain.model.vo.id.*;

import java.util.List;
import java.util.Map;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/26 23:06
 */
public class DeviceAggregate {
    private DeviceId id;

    // 只持有 ID 引用，不持有完整实体
    private List<DriveId> driveIds;
    private List<RobotId> robotIds;
    private List<SlotId> slotIds;           // 如果槽位非常多，可进一步优化

    private Map<SlotId, DiscId> occupiedSlots;  // 位置映射表（可以放在这里或独立表）
}
