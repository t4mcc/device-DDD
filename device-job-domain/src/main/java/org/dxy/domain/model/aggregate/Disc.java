package org.dxy.domain.model.aggregate;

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
import org.dxy.domain.model.vo.SideType;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.TaskId;

import java.time.LocalDateTime;

/**
 * 聚合根：物理光盘。
 * <p>物理光盘只维护身份、编码、序列号、所属设备、型号、位置和当前朝上盘面；
 * 盘面容量、已用空间和状态属于独立的 {@link DiscSide} 聚合。</p>
 * <p>光盘位置由本聚合的 {@code currentLocation} 唯一权威；光驱、机械手、盘匣只维护自身状态。</p>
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
    /** 光盘型号（人工登记或扫描确认） */
    private DiscModel model;
    /** 当前实时位置（在盘匣/在光驱/携带/未知） */
    private DiscLocation currentLocation;
    /** 当前朝上的盘面；确认型号前默认 A，单面盘固定 A */
    private SideType faceUpSide;

    /**
     * 入库登记一张光盘：只记录身份与位置，型号未知。
     */
    public static Disc create(DiscId discId, String discCode, DeviceId deviceId, DiscLocation homeLocation) {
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
                .homeLocation(homeLocation)
                .currentLocation(homeLocation)
                .faceUpSide(SideType.A)
                .build();
    }

    /**
     * 从持久化状态还原物理光盘。
     */
    public static Disc load(DiscId discId, String discCode, DiscSerialNumber serialNumber, DiscModel model,
                            DiscLocation homeLocation, DiscLocation currentLocation, DeviceId deviceId,
                            SideType faceUpSide) {
        SideType effectiveFaceUpSide = faceUpSide != null ? faceUpSide : SideType.A;
        if (model != null && !model.isDoubleSided() && effectiveFaceUpSide != SideType.A) {
            throw new IllegalArgumentException("单面盘的朝上盘面只能是 A");
        }
        return Disc.builder()
                .discId(discId)
                .discCode(discCode)
                .serialNumber(serialNumber)
                .model(model)
                .homeLocation(homeLocation)
                .currentLocation(currentLocation)
                .deviceId(deviceId)
                .faceUpSide(effectiveFaceUpSide)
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

    /**
     * 确认光盘型号；只记录物理光盘的型号与朝上盘面，不创建盘面。
     */
    public void confirmSpec(DiscModel model) {
        if (model == null) {
            throw new IllegalArgumentException("光盘型号不能为空");
        }
        if (this.model != null && this.model.getSideCount() != model.getSideCount()) {
            throw new DomainException("光盘 " + discCode + " 已确认 " + this.model.getSideCount()
                    + " 面的型号，不能改为 " + model.getSideCount() + " 面的型号 " + model.getModel());
        }
        this.model = model;
        if (!model.isDoubleSided() || faceUpSide == null) {
            this.faceUpSide = SideType.A;
        }
    }

    /**
     * 确认翻盘结果：只允许双面盘在 A、B 之间切换；单面盘拒绝。
     */
    public void confirmFlipped(SideType newFaceUpSide) {
        if (newFaceUpSide == null) {
            throw new IllegalArgumentException("翻盘后的盘面不能为空");
        }
        if (!isDoubleSided()) {
            throw new DomainException("光盘 " + discCode + " 是单面盘，不能翻盘");
        }
        if (faceUpSide == null) {
            faceUpSide = SideType.A;
        }
        if (newFaceUpSide != faceUpSide.flip()) {
            throw new DomainException("光盘 " + discCode + " 当前朝上为 " + faceUpSide
                    + "，翻盘后的盘面只能是 " + faceUpSide.flip());
        }
        this.faceUpSide = newFaceUpSide;
    }

    /** 当前朝上盘面是否为指定盘面。 */
    public boolean isFaceUp(SideType side) {
        return faceUpSide == side;
    }

    public boolean hasRegisteredSpec() {
        return model != null;
    }

    /** 取已确认型号；未确认时拒绝。 */
    public DiscModel requireSpec() {
        if (model == null) {
            throw new DomainException("光盘未确认规格: " + discId.value());
        }
        return model;
    }

    /** 盘面数量：0 表示未确认型号，1 表示单面盘，2 表示双面盘。 */
    public int sideCount() {
        return model == null ? 0 : model.getSideCount();
    }

    public boolean isDoubleSided() {
        return model != null && model.isDoubleSided();
    }

    public boolean isSingleSided() {
        return model != null && !model.isDoubleSided();
    }

    /** 绑定常规介质操作；物理上必须已登记型号且在盘匣中。 */
    public boolean bind(TaskId taskId) {
        if (!modelRegisteredAndInLibrary()) {
            addEvent(DiscBindingFailedEvent.builder()
                    .taskId(taskId)
                    .discId(discId)
                    .errorCode("DISC_NOT_AVAILABLE")
                    .reason("光盘不可用于当前操作: model=" + model
                            + ", location=" + currentLocation)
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

    /** 扫描用于识别介质事实，不受型号与生命周期限制，只要求位于盘匣槽位。 */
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
        this.currentLocation = new org.dxy.domain.model.vo.DiscLocation.Unknown();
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

    /** 校验光盘位于盘匣。 */
    public void ensureInLibrary() {
        if (!isInLibrary()) {
            throw new DomainException("光盘不在盘匣槽位: " + discId.value());
        }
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

    private boolean modelRegisteredAndInLibrary() {
        return model != null && currentLocation instanceof DiscLocation.InMagazineSlot;
    }
}
