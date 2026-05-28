package org.dxy.type.dto.device;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeviceConfigSnapshot {
    private Long deviceId;
    private String deviceCode;
    private String deviceName;
    private List<DriveConfig> drives;
    private List<MagazineConfig> magazines;
    private List<SlotConfig> slots;
    private List<RobotConfig> robots;
    private LocalDateTime collectedAt;
}
