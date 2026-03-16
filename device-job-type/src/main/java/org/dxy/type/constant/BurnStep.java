package org.dxy.type.constant;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/16 22:35
 */
public enum BurnStep {
    INIT,          // 初始化
    FETCH_DISC,    // 取盘
    LOAD_DISC,     // 放盘
    BURN,          // 刻录
    VERIFY,        // 校验
    RETURN_DISC,   // 还盘
    FINISHED,      // 完成
    FAILED;         // 失败


    public boolean canNext() {
        return this != FINISHED && this != FAILED;
    }

    public boolean isFinished() {
        return this == FINISHED;
    }

    public boolean isFailed() {
        return this == FAILED;
    }
}
