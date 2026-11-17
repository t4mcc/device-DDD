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
import org.dxy.domain.model.vo.DiscScanResult;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.DiscStatus;

import java.time.LocalDateTime;

/**
 * 聚合根：光盘（归属位置/当前位置分离、介质生命周期与启停控制分离）。
 * <p>位置用类型化 {@link DiscLocation} 表达（容器 + 槽内位置），不再散落多个可空字段。
 * 型号由人工登记，标称容量和实际可写容量都由型号推导；型号未登记、位置未知、
 * 介质损坏或被禁用时，不能参与任务分配。
 * {@code discCode} 是系统登记的业务编码，{@code serialNumber} 是底层刻录后返回的介质序列号。</p>
 */
@Getter
@Builder(access = AccessLevel.PRIVATE)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Disc extends Aggregate {

    /** 光盘ID */
    private final DiscId discId;
    /** 光盘编码（系统登记的业务标识） */
    private final String discCode;
    /** 所属设备 */
    private final DeviceId deviceId;
    /** 归属位置（入库登记时固化，永不变化；归还目标） */
    private final DiscLocation homeLocation;
    /** 底层设备分配的光盘序列号（刻录后回写） */
    private DiscSerialNumber serialNumber;
    /** 光盘型号（人工登记） */
    private DiscModel model;
    /** 已分配/已写入空间（字节） */
    private long usedCapacity;
    /** 介质生命周期：待确认/空白/已写入未封口/已封口/损坏 */
    private DiscStatus status;
    /** 是否被禁用 */
    private boolean disabled;
    /** 当前实时位置（在库/在光驱/携带/未知） */
    private DiscLocation currentLocation;

    public static Disc create(DiscId discId, String discCode, DeviceId deviceId,
                              DiscLocation homeLocation) {
        if (discId == null || discId.value() == null) {
            throw new IllegalArgumentException("光盘ID不能为空");
        }
        if (discCode == null || discCode.isBlank()) {
            throw new IllegalArgumentException("光盘编码不能为空");
        }
        if (deviceId == null || deviceId.value() == null) {
            throw new IllegalArgumentException("所属设备不能为空");
        }
        if (!(homeLocation instanceof DiscLocation.InMagazineSlot)) {
            throw new IllegalArgumentException("光盘归属位置必须是盘匣槽位");
        }
        return Disc.builder()
                .discId(discId)
                .discCode(discCode)
                .deviceId(deviceId)
                .usedCapacity(0L)
                .homeLocation(homeLocation)
                .status(DiscStatus.UNKNOWN)
                .disabled(false)
                .currentLocation(homeLocation)
                .build();
    }

    public static Disc load(DiscId discId, String discCode, DiscSerialNumber serialNumber, DiscModel model,
                            long usedCapacity, boolean disabled,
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
                .disabled(disabled)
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

    /** 人工确认介质型号和生命周期，用于批量登记无需逐盘扫描的介质。 */
    public void confirmMedia(DiscModel model, DiscStatus status) {
        if (status == null || status == DiscStatus.UNKNOWN) {
            throw new IllegalArgumentException("人工确认必须指定明确的介质状态");
        }
        confirmSpec(model);
        if (status == DiscStatus.BLANK && usedCapacity > 0) {
            throw new DomainException("已有写入记录的光盘不能确认为空白盘: " + discId.value());
        }
        this.status = status;
    }

    /** 标称容量（字节）；未登记型号时返回 null。 */
    public Long getCapacity() {
        return model != null ? model.getCapacity() : null;
    }

    /** 实际可写容量（字节）；未登记型号时返回 null。 */
    public Long getUsableCapacity() {
        return model != null ? model.getUsableCapacity() : null;
    }

    /** 禁用，禁止参与新的任务分配。 */
    public void disable() {
        this.disabled = true;
    }

    /** 解除禁用；其他业务资格仍由介质状态、规格和位置决定。 */
    public void enable() {
        if (status == DiscStatus.DAMAGED) {
            throw new DomainException("损坏光盘不能启用: " + discId.value());
        }
        this.disabled = false;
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

    /** 是否可从盘匣绑定到迁移等常规介质操作。 */
    public boolean isAvailableForOperation() {
        return (status == DiscStatus.BLANK
                || status == DiscStatus.UNFINALIZED
                || status == DiscStatus.FINALIZED)
                && !disabled
                && hasRegisteredSpec()
                && currentLocation instanceof DiscLocation.InMagazineSlot;
    }

    /** 刻录前校验业务可用性，给出具体失败原因。 */
    public void ensureAvailableForBurn() {
        if (model == null) {
            throw new DomainException("光盘未登记型号: " + discId.value());
        }
        if (disabled) {
            throw new DomainException("光盘已被禁用: " + discId.value());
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
                            + ", disabled=" + disabled)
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

    /** 扫描用于识别介质事实，不受生命周期、型号和禁用状态限制。 */
    public boolean bindForScan(TaskId taskId) {
        if (!(currentLocation instanceof DiscLocation.InMagazineSlot)) {
            addEvent(DiscBindingFailedEvent.builder()
                    .taskId(taskId)
                    .discId(discId)
                    .errorCode("DISC_NOT_IN_MAGAZINE")
                    .reason("光盘不在盘匣槽位")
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

    /** 应用光驱识别出的介质型号和生命周期；未识别出的字段保持原值。 */
    public void applyScanResult(DiscScanResult result) {
        if (result == null || !result.success()) {
            throw new IllegalArgumentException("扫描结果必须成功");
        }
        if (result.model() != null) {
            if (usedCapacity > result.model().getUsableCapacity()) {
                throw new DomainException("扫描型号容量小于已写入空间: " + discId.value());
            }
            this.model = result.model();
        }
        if (result.status() != null) {
            this.status = result.status();
        }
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
