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
import org.dxy.domain.exception.DomainException;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.DiscSerialNumber;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.DiscStatus;

import java.time.LocalDateTime;

/**
 * 聚合根：光盘（归属位置/当前位置分离、介质生命周期与人工控制分离）。
 * <p>位置用类型化 {@link DiscLocation} 表达（容器 + 槽内位置），不再散落多个可空字段。
 * 型号由人工登记，标称容量和实际可写容量都由型号推导；型号未登记、位置未知、
 * 介质损坏或人工禁用时，不能参与任务分配。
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
    /** 介质生命周期：空白/已封口/损坏 */
    private DiscStatus status;
    /** 是否被人工禁用 */
    private boolean manuallyDisabled;
    /** 当前实时位置（在库/在光驱/携带/未知） */
    private DiscLocation currentLocation;

    public static Disc create(DiscId discId, String discCode, DiscLocation homeLocation) {
        return Disc.builder()
                .discId(discId)
                .discCode(discCode)
                .usedCapacity(0L)
                .homeLocation(homeLocation)
                .status(DiscStatus.BLANK)
                .manuallyDisabled(false)
                .currentLocation(homeLocation)
                .build();
    }

    public static Disc load(DiscId discId, String discCode, DiscSerialNumber serialNumber, DiscModel model,
                            long usedCapacity, boolean manuallyDisabled,
                            DiscLocation homeLocation, DiscStatus status,
                            DiscLocation currentLocation, DeviceId deviceId) {
        return Disc.builder()
                .discId(discId)
                .discCode(discCode)
                .serialNumber(serialNumber)
                .model(model)
                .usedCapacity(usedCapacity)
                .homeLocation(homeLocation)
                .status(status)
                .manuallyDisabled(manuallyDisabled)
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
            throw new DomainException("光盘序列号已存在，不能覆盖: " + discId.value());
        }
        this.serialNumber = serialNumber;
    }

    /** 人工确认型号；标称容量和实际可写容量都由型号推导。 */
    public void confirmSpec(DiscModel model) {
        if (model == null) {
            throw new IllegalArgumentException("光盘型号不能为空");
        }
        if (usedCapacity > model.getUsableCapacity()) {
            throw new DomainException("实际可写容量不能小于已写入空间");
        }
        this.model = model;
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
        this.manuallyDisabled = true;
    }

    /** 解除人工禁用；其他业务资格仍由介质状态、规格和位置决定。 */
    public void enable() {
        if (status == DiscStatus.DAMAGED) {
            throw new DomainException("损坏光盘不能启用: " + discId.value());
        }
        this.manuallyDisabled = false;
    }

    public boolean hasRegisteredSpec() {
        return model != null;
    }

    /** 是否具备参与刻录分配的业务条件（仍需物理在库）。 */
    public boolean isAvailableForBurn() {
        return status == DiscStatus.BLANK
                && isAvailableForOperation()
                && hasRegisteredSpec();
    }

    /** 是否可从盘匣绑定到扫描、迁移等介质操作。 */
    public boolean isAvailableForOperation() {
        return status != DiscStatus.DAMAGED
                && !manuallyDisabled
                && hasRegisteredSpec()
                && currentLocation instanceof DiscLocation.InMagazineSlot;
    }

    /** 刻录前校验业务可用性，给出具体失败原因。 */
    public void ensureAvailableForBurn() {
        if (model == null) {
            throw new DomainException("光盘未登记型号: " + discId.value());
        }
        if (manuallyDisabled) {
            throw new DomainException("光盘已被人工禁用: " + discId.value());
        }
        if (status != DiscStatus.BLANK) {
            throw new DomainException("光盘不是空白盘: " + discId.value() + "（状态 " + status + "）");
        }
        if (!(currentLocation instanceof DiscLocation.InMagazineSlot)) {
            throw new DomainException("光盘不在盘匣槽位: " + discId.value());
        }
    }

    /** 记录已分配/已写入空间；未登记型号或超出实际可写容量时拒绝。 */
    public void addUsedCapacity(long bytes) {
        if (bytes <= 0) {
            throw new IllegalArgumentException("写入空间必须大于0");
        }
        Long usableCapacity = getUsableCapacity();
        if (usableCapacity == null) {
            throw new DomainException("光盘未登记型号: " + discId.value());
        }
        long nextUsed = Math.addExact(usedCapacity, bytes);
        if (nextUsed > usableCapacity) {
            throw new DomainException("光盘实际可写容量不足: " + discId.value());
        }
        this.usedCapacity = nextUsed;
    }

    public boolean bind(TaskId taskId) {
        if (!isAvailableForOperation()) {
            addEvent(DiscBindingFailedEvent.builder()
                    .taskId(taskId)
                    .discId(discId)
                    .errorCode("DISC_NOT_AVAILABLE")
                    .reason("光盘不可用于当前操作: status=" + status
                            + ", manuallyDisabled=" + manuallyDisabled)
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

    /** 更新当前位置；移动光盘不得改变介质生命周期。 */
    public void updateLocation(TaskId taskId, DiscLocation newLocation) {
        if (newLocation == null) {
            throw new IllegalArgumentException("光盘位置不能为空");
        }
        this.currentLocation = newLocation;
        addEvent(DiscLocationUpdatedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .location(this.currentLocation)
                .build());
    }

    /** 标记异常暂态（位置未知）。 */
    public void markAbnormal(TaskId taskId) {
        this.currentLocation = new DiscLocation.Unknown();
        addEvent(DiscLocationUpdatedEvent.builder()
                .taskId(taskId)
                .discId(discId)
                .location(this.currentLocation)
                .build());
    }

    /** 人工恢复到指定位置。 */
    public void recover(DiscLocation newLocation, String handler) {
        if (newLocation == null || newLocation instanceof DiscLocation.Unknown) {
            throw new IllegalArgumentException("恢复位置必须明确");
        }
        this.currentLocation = newLocation;
        addEvent(DiscRecoveredEvent.builder()
                .discId(discId)
                .location(this.currentLocation)
                .handler(handler)
                .build());
    }

    public boolean isInLibrary() {
        return currentLocation instanceof DiscLocation.InMagazineSlot;
    }

    /** 校验光盘可用于抓取。 */
    public void ensureInLibrary() {
        if (!isInLibrary()) {
            throw new DomainException("光盘不在盘匣槽位: " + discId.value());
        }
    }

    /** 刻录成功并封口。 */
    public void finalizeBurn(long writtenBytes) {
        if (status == DiscStatus.FINALIZED && usedCapacity == writtenBytes) {
            return;
        }
        if (status != DiscStatus.BLANK) {
            throw new DomainException("只有空白盘可以完成刻录: " + discId.value());
        }
        addUsedCapacity(writtenBytes);
        this.status = DiscStatus.FINALIZED;
    }

    /** 标记介质损坏。 */
    public void markDamaged() {
        this.status = DiscStatus.DAMAGED;
    }

    /** 取光盘当前所在的盘匣槽位；不在盘匣时拒绝。 */
    public DiscLocation.InMagazineSlot requireMagazineLocation() {
        if (!(currentLocation instanceof DiscLocation.InMagazineSlot slot)) {
            throw new DomainException("光盘不在盘匣槽位: " + discId.value());
        }
        return slot;
    }

    /** 取光盘归属的盘匣槽位；没有归属位置时拒绝。 */
    public DiscLocation.InMagazineSlot requireHomeMagazineLocation() {
        if (!(homeLocation instanceof DiscLocation.InMagazineSlot slot)) {
            throw new DomainException("光盘没有盘匣原位: " + discId.value());
        }
        return slot;
    }
}
