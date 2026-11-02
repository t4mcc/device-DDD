package org.dxy.domain.model.aggregate;

import org.dxy.domain.model.vo.id.DeviceId;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.drive.DriveReservationFailedEvent;
import org.dxy.domain.event.drive.DriveReservedEvent;
import org.dxy.domain.event.drive.DriveStatusChangedEvent;
import org.dxy.domain.event.drive.TrayEjectedEvent;
import org.dxy.domain.event.drive.TrayRetractedEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.DriveStatus;
import org.dxy.domain.model.vo.TrayState;

import java.time.LocalDateTime;

/**
 * 聚合根：光驱（独占、抽片状态、装载）
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Drive extends Aggregate {

    /** 光驱ID */
    private DriveId driveId;
    /** 所属设备 */
    private DeviceId deviceId;
    /** 光驱状态：空闲/忙碌/故障/离线 */
    private DriveStatus status;
    /** 当前装载的光盘；空表示无盘，通过 {@link #hasDisc()} / {@link #currentDisc()} 访问。 */
    @Getter(AccessLevel.NONE)
    private DiscId currentDiscId;
    /** 抽片状态：收回/弹出 */
    private TrayState trayState;

    public static Drive create(DriveId driveId, DeviceId deviceId) {
        return Drive.builder()
                .driveId(driveId)
                .deviceId(deviceId)
                .status(DriveStatus.IDLE)
                .trayState(TrayState.RETRACTED)
                .build();
    }

    public static Drive load(DriveId driveId, DeviceId deviceId, DriveStatus status, DiscId currentDiscId, TrayState trayState) {
        return Drive.builder()
                .driveId(driveId)
                .deviceId(deviceId)
                .status(status)
                .currentDiscId(currentDiscId)
                .trayState(trayState != null ? trayState : TrayState.RETRACTED)
                .build();
    }

    public boolean isIdle() {
        return status == DriveStatus.IDLE;
    }

    /** 光驱内是否装载光盘。 */
    public boolean hasDisc() {
        return currentDiscId != null;
    }

    /** 当前装载的光盘；无盘时返回 null。 */
    public DiscId currentDisc() {
        return currentDiscId;
    }

    public boolean reserve(TaskId taskId) {
        if (status != DriveStatus.IDLE) {
            addEvent(DriveReservationFailedEvent.builder()
                    .taskId(taskId)
                    .deviceId(deviceId)
                    .driveId(driveId)
                    .errorCode("DRIVE_NOT_IDLE")
                    .reason("光驱不空闲")
                    .build());
            return false;
        }
        this.status = DriveStatus.BUSY;
        addEvent(DriveReservedEvent.builder()
                .taskId(taskId)
                .deviceId(deviceId)
                .driveId(driveId)
                .reservedTime(LocalDateTime.now())
                .build());
        return true;
    }

    public void loadDisc(TaskId taskId, DiscId discId) {
        this.currentDiscId = discId;
        addEvent(org.dxy.domain.event.drive.DriveLoadedEvent.builder()
                .taskId(taskId)
                .driveId(driveId)
                .discId(discId)
                .build());
    }

    public void release(TaskId taskId) {
        this.status = DriveStatus.IDLE;
        this.currentDiscId = null;
        this.trayState = TrayState.RETRACTED;
        addEvent(org.dxy.domain.event.drive.DriveReleasedEvent.builder()
                .taskId(taskId)
                .driveId(driveId)
                .build());
    }

    public void forceRelease(TaskId taskId) {
        this.status = DriveStatus.IDLE;
        this.currentDiscId = null;
        this.trayState = TrayState.RETRACTED;
        addEvent(org.dxy.domain.event.drive.DriveForceReleasedEvent.builder()
                .taskId(taskId)
                .driveId(driveId)
                .reason("termination")
                .build());
    }

    public void ejectTray(TaskId taskId) {
        this.trayState = TrayState.EJECTED;
        addEvent(TrayEjectedEvent.builder()
                .taskId(taskId)
                .driveId(driveId)
                .ejectedTime(LocalDateTime.now())
                .build());
    }

    public void retractTray(TaskId taskId) {
        this.trayState = TrayState.RETRACTED;
        addEvent(TrayRetractedEvent.builder()
                .taskId(taskId)
                .driveId(driveId)
                .retractedTime(LocalDateTime.now())
                .build());
    }

    public void changeStatus(DriveStatus newStatus) {
        DriveStatus oldStatus = this.status;
        this.status = newStatus;
        addEvent(DriveStatusChangedEvent.builder()
                .deviceId(deviceId)
                .driveId(driveId)
                .oldStatus(oldStatus)
                .newStatus(newStatus)
                .build());
    }

    /** 清除光驱故障（维护/复位）：FAULT → IDLE。 */
    public void clearFault() {
        if (this.status != DriveStatus.FAULT) {
            return;
        }
        changeStatus(DriveStatus.IDLE);
    }
}
