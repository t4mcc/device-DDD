package org.dxy.domain.service;

import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.DiscSide;
import org.dxy.domain.model.vo.SideType;

/**
 * 分配目标：物理光盘上的一个盘面聚合。
 * <p>容量、剩余空间和写入记账全部来自 {@link DiscSide}；{@link Disc} 只提供物理位置与光盘标识。</p>
 */
public record DiscSideTarget(Disc disc, DiscSide discSide) {

    public DiscSideTarget {
        if (disc == null) {
            throw new IllegalArgumentException("物理光盘不能为空");
        }
        if (discSide == null) {
            throw new IllegalArgumentException("盘面不能为空");
        }
    }

    /** 盘面类型。 */
    public SideType side() {
        return discSide.getSide();
    }

    /** 该盘面的实际可写容量。 */
    public long usableCapacity() {
        return discSide.getUsableCapacity();
    }

    /** 该盘面的剩余容量。 */
    public long remainingCapacity() {
        return discSide.remainingCapacity();
    }

    /** 该盘面是否还能写入。 */
    public boolean isWritable() {
        return discSide.isWritable();
    }

    /** 记录该盘面已使用的容量。 */
    public void recordUsed(long bytes) {
        discSide.addUsedCapacity(bytes);
    }
}
