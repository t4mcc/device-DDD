package org.dxy.domain.model.aggregate;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/12 20:58
 */
@Getter
@AllArgsConstructor
public class Drive {
    /** 光驱唯一标识 */
    private DriveId driveId;

    /** 当前光驱中加载的光盘ID，如果为空表示光驱空闲 */
    private DiscId loadedDiscId;



    // ================== 领域行为 ==================

    /**
     * 校验光驱是否空闲
     *
     * @throws IllegalStateException 如果光驱已被占用
     */
    public void checkIdle() {
        if (loadedDiscId != null) {
            throw new IllegalStateException("光驱已被占用，当前光盘ID：" + loadedDiscId);
        }
    }

    /**
     * 光驱加载光盘
     *
     * @param discId 要加载的光盘ID
     */
    public void loadDisc(DiscId discId) {
        checkIdle();  // 保证光驱空闲才能加载
        this.loadedDiscId = discId;
    }

    /**
     * 光驱移除光盘
     */
    public void removeDisc() {
        if (loadedDiscId == null) {
            throw new IllegalStateException("光驱为空，没有光盘可以移除");
        }
        this.loadedDiscId = null;
    }

    /**
     * 是否空闲
     *
     * @return true 表示空闲
     */
    public boolean isIdle() {
        return loadedDiscId == null;
    }

    /**
     * 获取当前光盘ID
     *
     * @return 光盘ID，可能为空
     */
    public DiscId currentDisc() {
        return loadedDiscId;
    }

    public void allocateToTask(TaskId taskId) {

    }

    public void discInserted(DiscId discId) {
    }

    public void completeBurning() {
    }

    public void burnFailed(String errorCode, String errorReason) {
    }

    public void returnCompleted() {
    }

    public void returnFailed(String errorCode, String errorReason) {
    }
}
