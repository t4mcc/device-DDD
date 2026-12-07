package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.exception.DomainException;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.DiscSideStatus;
import org.dxy.domain.model.vo.SideType;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DiscSideId;

/**
 * 聚合根：光盘盘面。
 * <p>盘面是独立业务对象，维护单面的标称容量、可写容量、已用容量与状态；
 * 通过 {@link DiscId} 关联物理光盘，不作为光盘聚合的子实体。</p>
 */
@Getter
@Builder(access = AccessLevel.PRIVATE)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class DiscSide extends Aggregate {

    /** 盘面标识 */
    private final DiscSideId discSideId;

    /** 所属物理光盘 */
    private final DiscId discId;

    /** A / B 面 */
    private final SideType side;

    /** 该面标称容量（字节），由型号推导 */
    private final long capacity;

    /** 该面实际可写容量（字节），由型号推导 */
    private final long usableCapacity;

    /** 该面已使用容量（字节） */
    private long usedCapacity;

    /** 该面状态 */
    private DiscSideStatus status;

    /** 是否被禁用 */
    private boolean disabled;

    /**
     * 按型号创建盘面。
     *
     * @param discSideId 盘面标识
     * @param discId     所属光盘
     * @param side       盘面类型
     * @param model      光盘型号
     * @return 盘面
     */
    public static DiscSide create(DiscSideId discSideId, DiscId discId, SideType side, DiscModel model) {
        if (discSideId == null || discSideId.value() == null) {
            throw new IllegalArgumentException("盘面ID不能为空");
        }
        if (discId == null || discId.value() == null) {
            throw new IllegalArgumentException("所属光盘不能为空");
        }
        if (side == null) {
            throw new IllegalArgumentException("盘面类型不能为空");
        }
        if (model == null) {
            throw new IllegalArgumentException("光盘型号不能为空");
        }
        if (!model.sides().contains(side)) {
            throw new IllegalArgumentException("型号 " + model.getModel() + " 不包含盘面 " + side);
        }
        return DiscSide.builder()
                .discSideId(discSideId)
                .discId(discId)
                .side(side)
                .capacity(model.capacityPerSide())
                .usableCapacity(model.usableCapacityPerSide())
                .usedCapacity(0L)
                .status(DiscSideStatus.UNUSED)
                .disabled(false)
                .build();
    }

    /**
     * 从持久化状态还原盘面。
     *
     * @param discSideId     盘面标识
     * @param discId         所属光盘
     * @param side           盘面类型
     * @param capacity       标称容量
     * @param usableCapacity 实际可写容量
     * @param usedCapacity   已用容量
     * @param status         盘面状态
     * @param disabled       是否禁用
     * @return 盘面
     */
    public static DiscSide load(DiscSideId discSideId, DiscId discId, SideType side, long capacity,
                                long usableCapacity, long usedCapacity, DiscSideStatus status, boolean disabled) {
        if (discSideId == null || discSideId.value() == null) {
            throw new IllegalArgumentException("盘面ID不能为空");
        }
        if (discId == null || discId.value() == null) {
            throw new IllegalArgumentException("所属光盘不能为空");
        }
        if (side == null) {
            throw new IllegalArgumentException("盘面类型不能为空");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("盘面标称容量必须大于0: " + capacity);
        }
        if (usableCapacity <= 0 || usableCapacity > capacity) {
            throw new IllegalArgumentException("盘面实际可写容量不合法: " + usableCapacity);
        }
        if (usedCapacity < 0 || usedCapacity > usableCapacity) {
            throw new IllegalArgumentException("盘面已用容量不合法: " + usedCapacity);
        }
        if (status == null) {
            throw new IllegalArgumentException("盘面状态不能为空");
        }
        return DiscSide.builder()
                .discSideId(discSideId)
                .discId(discId)
                .side(side)
                .capacity(capacity)
                .usableCapacity(usableCapacity)
                .usedCapacity(usedCapacity)
                .status(status)
                .disabled(disabled)
                .build();
    }

    /** 该面剩余可写容量。 */
    public long remainingCapacity() {
        return Math.max(0L, usableCapacity - usedCapacity);
    }

    /** 该面是否还能写入。 */
    public boolean isWritable() {
        return !disabled && status.isWritable() && usedCapacity < usableCapacity;
    }

    /** 是否已封盘。 */
    public boolean isClosed() {
        return status.isClosed();
    }

    /** 是否异常。 */
    public boolean isAbnormal() {
        return status.isAbnormal();
    }

    /** 禁用，禁止参与新的任务分配。 */
    public void disable() {
        this.disabled = true;
    }

    /** 解除禁用。 */
    public void enable() {
        this.disabled = false;
    }

    /**
     * 记录已写入容量；写满后自动进入 FULL。
     *
     * @param bytes 写入字节数
     */
    public void addUsedCapacity(long bytes) {
        if (bytes <= 0) {
            throw new IllegalArgumentException("写入容量必须大于0");
        }
        if (!status.isWritable()) {
            throw new DomainException(side + " 面当前状态为 " + status + "，不能写入");
        }
        long nextUsed = Math.addExact(usedCapacity, bytes);
        if (nextUsed > usableCapacity) {
            throw new DomainException(side + " 面剩余容量不足");
        }
        this.usedCapacity = nextUsed;
        if (usedCapacity == usableCapacity) {
            transitionTo(DiscSideStatus.FULL);
        } else if (status == DiscSideStatus.UNUSED) {
            transitionTo(DiscSideStatus.WRITING);
        }
    }

    /** 封盘：该面转为只读。 */
    public void close() {
        if (status == DiscSideStatus.CLOSED) {
            return;
        }
        transitionTo(DiscSideStatus.CLOSED);
    }

    /** 标记盘面异常。 */
    public void markAbnormal() {
        if (status == DiscSideStatus.ABNORMAL) {
            return;
        }
        transitionTo(DiscSideStatus.ABNORMAL);
    }

    /** 维护复位：异常盘面恢复为未使用。 */
    public void reset() {
        if (status == DiscSideStatus.ABNORMAL) {
            transitionTo(DiscSideStatus.UNUSED);
        }
    }

    /**
     * 应用扫描识别的盘面状态。
     *
     * @param next 目标状态
     */
    public void applyScanStatus(DiscSideStatus next) {
        if (next == null) {
            throw new IllegalArgumentException("盘面状态不能为空");
        }
        if (status != next) {
            transitionTo(next);
        }
    }

    /**
     * 切换盘面状态。
     *
     * @param next 目标状态
     */
    public void transitionTo(DiscSideStatus next) {
        if (next == null) {
            throw new IllegalArgumentException("盘面状态不能为空");
        }
        if (status == next) {
            return;
        }
        if (!status.canTransitionTo(next)) {
            throw new DomainException(side + " 面状态不能从 " + status + " 变为 " + next);
        }
        this.status = next;
    }
}
