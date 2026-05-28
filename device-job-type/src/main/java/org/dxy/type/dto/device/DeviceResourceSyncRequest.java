package org.dxy.type.dto.device;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeviceResourceSyncRequest {
    private String deviceCode;
    private String deviceName;
    private String host;
    private Integer port;
}
