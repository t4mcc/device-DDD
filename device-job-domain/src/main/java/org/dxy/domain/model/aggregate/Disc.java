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

/**
 * 聚合根：光盘（原位/当前位置分离、物理状态）
 */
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

    public boolean bind(TaskId taskId) {
        if (status != DiscStatus.IN_LIBRARY) {
            addEvent(DiscBindingFailedEvent.builder()
                    .taskId(taskId)
                    .discId(discId)
                    .errorCode("DISC_NOT_IN_LIBRARY")
                    .reason("光盘不在库: " + status)
                    .build());
            return false;
        }
        addEvent(DiscBoundEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .sourceLocation(currentLocation)
                .boundTime(LocalDateTime.now())
                .build());
        return true;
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
        addEvent(org.dxy.domain.event.disc.DiscLocationUpdatedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .status(newStatus)
                .location(this.currentLocation)
                .currentDriveId(currentDriveId)
                .build());
    }

    public void markAbnormal(TaskId taskId) {
        this.status = DiscStatus.ABNORMAL;
        addEvent(org.dxy.domain.event.disc.DiscLocationUpdatedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .status(DiscStatus.ABNORMAL)
                .location(this.currentLocation)
                .currentDriveId(this.currentDriveId)
                .build());
    }

    public void recover(DiscPosition newLocation, String handler) {
        this.status = DiscStatus.IN_LIBRARY;
        if (newLocation != null) {
            this.currentLocation = newLocation;
        }
        this.currentDriveId = null;
        addEvent(org.dxy.domain.event.disc.DiscRecoveredEvent.builder()
                .discId(discId)
                .location(this.currentLocation)
                .handler(handler)
                .build());
    }

    public boolean isInLibrary() {
        return status == DiscStatus.IN_LIBRARY;
    }
}
