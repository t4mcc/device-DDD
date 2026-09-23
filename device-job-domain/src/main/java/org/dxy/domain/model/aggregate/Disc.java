package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.disc.DiscBoundEvent;
import org.dxy.domain.event.disc.DiscBindingFailedEvent;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.DiscStatus;

import java.time.LocalDateTime;

@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Disc extends Aggregate {

    private DiscId discId;
    private String discCode;
    private DiscPosition homeLocation;
    private DiscStatus status;
    private DiscPosition currentLocation;
    private DriveId currentDriveId;
    private Long deviceId;

    public static Disc create(DiscId discId, String discCode, DiscPosition homeLocation) {
        return Disc.builder()
                .discId(discId)
                .discCode(discCode)
                .homeLocation(homeLocation)
                .status(DiscStatus.IN_LIBRARY)
                .currentLocation(homeLocation)
                .build();
    }

    public static Disc load(DiscId discId, String discCode, DiscPosition homeLocation, DiscStatus status,
                            DiscPosition currentLocation, DriveId currentDriveId, Long deviceId) {
        return Disc.builder()
                .discId(discId)
                .discCode(discCode)
                .homeLocation(homeLocation)
                .status(status)
                .currentLocation(currentLocation)
                .currentDriveId(currentDriveId)
                .deviceId(deviceId)
                .build();
    }

    public void bind(TaskId taskId) {
        addEvent(DiscBoundEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .sourceLocation(currentLocation)
                .boundTime(LocalDateTime.now())
                .build());
    }

    public void bindFailed(TaskId taskId, String errorCode, String reason) {
        addEvent(DiscBindingFailedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .errorCode(errorCode)
                .reason(reason)
                .build());
    }

    public void updateLocation(TaskId taskId, DiscStatus newStatus, DiscPosition newLocation, DriveId currentDriveId) {
        this.status = newStatus;
        if (newLocation != null) {
            this.currentLocation = newLocation;
        }
        this.currentDriveId = currentDriveId;
    }

    public void markAbnormal() {
        this.status = DiscStatus.ABNORMAL;
    }

    public void recover(DiscPosition newLocation, String handler) {
        this.status = DiscStatus.IN_LIBRARY;
        if (newLocation != null) {
            this.currentLocation = newLocation;
        }
        this.currentDriveId = null;
    }

    public boolean isInLibrary() {
        return status == DiscStatus.IN_LIBRARY;
    }
}
