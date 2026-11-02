package org.dxy.domain.model.aggregate;

import org.dxy.domain.model.vo.id.DeviceId;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.disc.DiscBoundEvent;
import org.dxy.domain.event.disc.DiscBindingFailedEvent;
import org.dxy.domain.event.disc.DiscLocationUpdatedEvent;
import org.dxy.domain.event.disc.DiscRecoveredEvent;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.DiscStatus;

import java.time.LocalDateTime;

/**
 * 聚合根：光盘（归属位置/当前位置分离、物理状态）。
 * <p>位置用类型化 {@link DiscLocation} 表达（容器 + 槽内位置），不再散落多个可空字段。</p>
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Disc extends Aggregate {

    /** 光盘ID */
    private DiscId discId;
    /** 光盘编码（业务标识） */
    private String discCode;
    /** 所属设备 */
    private DeviceId deviceId;
    /** 归属位置（入库登记时固化，永不变化；归还目标） */
    private DiscLocation homeLocation;
    /** 物理状态：在库/机械手携带/在光驱/异常暂态/出库离线/故障损坏 */
    private DiscStatus status;
    /** 当前实时位置（在库/在光驱/携带/未知） */
    private DiscLocation currentLocation;

    public static Disc create(DiscId discId, String discCode, DiscLocation homeLocation) {
        return Disc.builder()
                .discId(discId)
                .discCode(discCode)
                .homeLocation(homeLocation)
                .status(DiscStatus.IN_LIBRARY)
                .currentLocation(homeLocation)
                .build();
    }

    public static Disc load(DiscId discId, String discCode, DiscLocation homeLocation, DiscStatus status,
                            DiscLocation currentLocation, DeviceId deviceId) {
        return Disc.builder()
                .discId(discId)
                .discCode(discCode)
                .homeLocation(homeLocation)
                .status(status)
                .currentLocation(currentLocation)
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

    /** 更新状态与位置。 */
    public void updateLocation(TaskId taskId, DiscStatus newStatus, DiscLocation newLocation) {
        this.status = newStatus;
        if (newLocation != null) {
            this.currentLocation = newLocation;
        }
        addEvent(DiscLocationUpdatedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .status(newStatus)
                .location(this.currentLocation)
                .build());
    }

    /** 标记异常暂态（位置未知）。 */
    public void markAbnormal(TaskId taskId) {
        this.status = DiscStatus.ABNORMAL;
        addEvent(DiscLocationUpdatedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .status(DiscStatus.ABNORMAL)
                .location(this.currentLocation)
                .build());
    }

    /** 人工恢复到指定位置。 */
    public void recover(DiscLocation newLocation, String handler) {
        this.status = DiscStatus.IN_LIBRARY;
        if (newLocation != null) {
            this.currentLocation = newLocation;
        }
        addEvent(DiscRecoveredEvent.builder()
                .discId(discId)
                .location(this.currentLocation)
                .handler(handler)
                .build());
    }

    public boolean isInLibrary() {
        return status == DiscStatus.IN_LIBRARY;
    }

    /** 校验光盘可用于抓取。 */
    public void ensureInLibrary() {
        if (!isInLibrary()) {
            throw new IllegalStateException("光盘不在库: " + discId.value() + "（状态 " + status + "）");
        }
    }

    /** 取光盘当前所在的盘匣槽位；不在盘匣时拒绝。 */
    public DiscLocation.InMagazineSlot requireMagazineLocation() {
        if (!(currentLocation instanceof DiscLocation.InMagazineSlot slot)) {
            throw new IllegalStateException("光盘不在盘匣槽位: " + discId.value());
        }
        return slot;
    }

    /** 取光盘归属的盘匣槽位；没有归属位置时拒绝。 */
    public DiscLocation.InMagazineSlot requireHomeMagazineLocation() {
        if (!(homeLocation instanceof DiscLocation.InMagazineSlot slot)) {
            throw new IllegalStateException("光盘没有盘匣原位: " + discId.value());
        }
        return slot;
    }
}
