package org.dxy.type.dto.device;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeviceResourceSyncResult {
    private String deviceCode;
    private int driveCount;
    private int magazineCount;
    private int slotCount;
    private int robotCount;
    private int discCount;
    private int createdCount;
    private int updatedCount;
    private Map<String, Long> statusCounts;
}
