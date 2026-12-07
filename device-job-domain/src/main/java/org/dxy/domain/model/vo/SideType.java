package org.dxy.domain.model.vo;

/**
 * 光盘盘面类型：单面盘只有 A，双面盘有 A、B 两面。
 */
public enum SideType {

    /** A 面 */
    A,

    /** B 面 */
    B;

    /**
     * 另一面。
     *
     * @return A 面变 B 面，B 面变 A 面
     */
    public SideType flip() {
        return this == A ? B : A;
    }

    public boolean isA() {
        return this == A;
    }
}
