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
import org.dxy.domain.model.vo.DiscAvailability;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.DiscSerialNumber;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.DiscStatus;

import java.time.LocalDateTime;

/**
 * 聚合根：光盘（归属位置/当前位置分离、物理状态与业务可用性分离）。
 * <p>位置用类型化 {@link DiscLocation} 表达（容器 + 槽内位置），不再散落多个可空字段。
 * 型号由人工登记，标称容量和实际可写容量都由型号推导；未登记型号的光盘保持
 * {@link DiscAvailability#PENDING}，不能参与刻录分配。
 * {@code discCode} 是系统登记的业务编码，{@code serialNumber} 是底层刻录后返回的介质序列号。</p>
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Disc extends Aggregate {

    /** 光盘ID */
    private DiscId discId;
    /** 光盘编码（系统登记的业务标识） */
    private String discCode;
    /** 底层设备分配的光盘序列号（刻录后回写） */
    private DiscSerialNumber serialNumber;
    /** 光盘型号（人工登记） */
    private DiscModel model;
    /** 已分配/已写入空间（字节） */
    private long usedCapacity;
    /** 所属设备 */
    private DeviceId deviceId;
    /** 归属位置（入库登记时固化，永不变化；归还目标） */
    private DiscLocation homeLocation;
    /** 物理状态：在库/机械手携带/在光驱/异常暂态/出库离线/故障损坏 */
    private DiscStatus status;
    /** 业务可用性：待确认规格/可用/人工禁用 */
    private DiscAvailability availability;
    /** 当前实时位置（在库/在光驱/携带/未知） */
    private DiscLocation currentLocation;

    public static Disc create(DiscId discId, String discCode, DiscLocation homeLocation) {
        return Disc.builder()
                .discId(discId)
                .discCode(discCode)
                .usedCapacity(0L)
                .homeLocation(homeLocation)
                .status(DiscStatus.IN_LIBRARY)
                .availability(DiscAvailability.PENDING)
                .currentLocation(homeLocation)
                .build();
    }

    public static Disc load(DiscId discId, String discCode, DiscSerialNumber serialNumber, DiscModel model,
                            long usedCapacity, DiscAvailability availability,
                            DiscLocation homeLocation, DiscStatus status,
                            DiscLocation currentLocation, DeviceId deviceId) {
        DiscAvailability resolvedAvailability = availability != null ? availability : DiscAvailability.PENDING;
        if (resolvedAvailability == DiscAvailability.AVAILABLE && model == null) {
            resolvedAvailability = DiscAvailability.PENDING;
        }
        return Disc.builder()
                .discId(discId)
                .discCode(discCode)
                .serialNumber(serialNumber)
                .model(model)
                .usedCapacity(usedCapacity)
                .homeLocation(homeLocation)
                .status(status)
                .availability(resolvedAvailability)
                .currentLocation(currentLocation)
                .deviceId(deviceId)
                .build();
    }

    /** 回写底层设备分配的序列号；同一序列号重复回写幂等，冲突值拒绝覆盖。 */
    public void assignSerialNumber(DiscSerialNumber serialNumber) {
        if (serialNumber == null) {
            throw new IllegalArgumentException("光盘序列号不能为空");
        }
        if (this.serialNumber != null && !this.serialNumber.equals(serialNumber)) {
            throw new IllegalStateException("光盘序列号已存在，不能覆盖: " + discId.value());
        }
        this.serialNumber = serialNumber;
    }

    /** 人工确认型号；标称容量和实际可写容量都由型号推导，已禁用的光盘不会自动恢复可用。 */
    public void confirmSpec(DiscModel model) {
        if (model == null) {
            throw new IllegalArgumentException("光盘型号不能为空");
        }
        if (usedCapacity > model.getUsableCapacity()) {
            throw new IllegalArgumentException("实际可写容量不能小于已写入空间");
        }
        this.model = model;
        if (availability != DiscAvailability.DISABLED) {
            this.availability = DiscAvailability.AVAILABLE;
        }
    }

    /** 标称容量（字节）；未登记型号时返回 null。 */
    public Long getCapacity() {
        return model != null ? model.getCapacity() : null;
    }

    /** 实际可写容量（字节）；未登记型号时返回 null。 */
    public Long getUsableCapacity() {
        return model != null ? model.getUsableCapacity() : null;
    }

    /** 人工禁用，禁止参与新的刻录分配。 */
    public void disable() {
        this.availability = DiscAvailability.DISABLED;
    }

    /** 人工恢复；规格未登记时保持待确认。 */
    public void enable() {
        this.availability = hasRegisteredSpec() ? DiscAvailability.AVAILABLE : DiscAvailability.PENDING;
    }

    public boolean hasRegisteredSpec() {
        return model != null;
    }

    /** 是否具备参与刻录分配的业务条件（仍需物理在库）。 */
    public boolean isAvailableForBurn() {
        return status == DiscStatus.IN_LIBRARY
                && availability == DiscAvailability.AVAILABLE
                && hasRegisteredSpec();
    }

    /** 刻录前校验业务可用性，给出具体失败原因。 */
    public void ensureAvailableForBurn() {
        if (model == null) {
            throw new IllegalStateException("光盘未登记型号: " + discId.value());
        }
        if (availability != DiscAvailability.AVAILABLE) {
            throw new IllegalStateException("光盘不可用: " + discId.value() + "（" + availability + "）");
        }
        if (status != DiscStatus.IN_LIBRARY) {
            throw new IllegalStateException("光盘不在库: " + discId.value() + "（状态 " + status + "）");
        }
    }

    /** 记录已分配/已写入空间；未登记型号或超出实际可写容量时拒绝。 */
    public void addUsedCapacity(long bytes) {
        if (bytes <= 0) {
            throw new IllegalArgumentException("写入空间必须大于0");
        }
        Long usableCapacity = getUsableCapacity();
        if (usableCapacity == null) {
            throw new IllegalStateException("光盘未登记型号: " + discId.value());
        }
        long nextUsed = Math.addExact(usedCapacity, bytes);
        if (nextUsed > usableCapacity) {
            throw new IllegalStateException("光盘实际可写容量不足: " + discId.value());
        }
        this.usedCapacity = nextUsed;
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
