package org.dxy.type.dto.device;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AddDeviceResult {
    private Long taskId;
    private Long deviceId;
    private String deviceCode;
    private String deviceName;
    private List<Long> robotIds;
    private List<Long> driveIds;
    private List<Long> magazineIds;
    private List<Long> discIds;
    private DeviceResourceSyncResult syncResult;
}
