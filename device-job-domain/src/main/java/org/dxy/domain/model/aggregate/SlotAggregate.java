package org.dxy.domain.model.aggregate;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.dxy.domain.model.vo.id.SlotId;
import org.dxy.domain.model.vo.id.DiscId;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/12 21:06
 */
@Getter
@AllArgsConstructor
public class SlotAggregate {

    /** 盘位唯一标识 */
    private SlotId slotId;

    /** 当前盘位中存放的光盘ID，如果为空表示空盘位 */
    private DiscId discId;

    // ================== 领域行为 ==================

    /**
     * 校验盘位中是否存在指定光盘
     *
     * @param checkDiscId 待校验光盘ID
     * @throws IllegalStateException 如果光盘不在该盘位中
     */
    public void checkDiscExists(DiscId checkDiscId) {
        if (this.discId == null) {
            throw new IllegalStateException("盘位为空，没有光盘");
        }
        if (!this.discId.equals(checkDiscId)) {
            throw new IllegalStateException("光盘不在当前盘位，盘位光盘ID：" + this.discId + "，待校验光盘ID：" + checkDiscId);
        }
    }

    /**
     * 移除盘位中的光盘
     */
    public void removeDisc() {
        this.discId = null;
    }

    /**
     * 放入光盘到盘位
     */
    public void loadDisc(DiscId discId) {
        if (this.discId != null) {
            throw new IllegalStateException("盘位已被占用，无法放入光盘：" + discId);
        }
        this.discId = discId;
    }
}