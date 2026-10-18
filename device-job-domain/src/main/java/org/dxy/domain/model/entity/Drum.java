package org.dxy.domain.model.entity;

import lombok.Getter;
import org.dxy.domain.model.vo.DeviceLayout;
import org.dxy.type.constant.DrumStatus;

/**
 * 转筒（设备聚合内的子实体）。
 * <p>结构：{@code columns} 列 × {@code layers} 层 × {@code magazinesPerLayer} 盘匣/层，
 * 默认 6 列 × 15 层 × 5 盘匣 = 450 个盘匣；每盘匣 {@code slotsPerMagazine} 槽位 → 5400 个光盘位。</p>
 * <p>只承载转筒自身的几何与运行态（{@code status}/{@code currentColumn}）；
 * 领域事件由聚合根 {@link org.dxy.domain.model.aggregate.Device} 统一发布。</p>
 */
@Getter
public class Drum {

    /** 列数（转筒圆周均分的列，列号 0 基） */
    private final int columns;
    /** 层数（垂直方向层号） */
    private final int layers;
    /** 每层盘匣数 */
    private final int magazinesPerLayer;
    /** 每个盘匣的槽位数 */
    private final int slotsPerMagazine;
    /** 转筒状态：旋转中 / 静止锁定 */
    private DrumStatus status;
    /** 当前对准机械手的列（0 基） */
    private Integer currentColumn;

    private Drum(int columns, int layers, int magazinesPerLayer, int slotsPerMagazine,
                 DrumStatus status, Integer currentColumn) {
        if (columns <= 0) {
            throw new IllegalArgumentException("列数必须为正: " + columns);
        }
        if (layers <= 0) {
            throw new IllegalArgumentException("层数必须为正: " + layers);
        }
        if (magazinesPerLayer <= 0) {
            throw new IllegalArgumentException("每层盘匣数必须为正: " + magazinesPerLayer);
        }
        if (slotsPerMagazine <= 0) {
            throw new IllegalArgumentException("每盘匣槽位数必须为正: " + slotsPerMagazine);
        }
        this.columns = columns;
        this.layers = layers;
        this.magazinesPerLayer = magazinesPerLayer;
        this.slotsPerMagazine = slotsPerMagazine;
        this.status = status != null ? status : DrumStatus.LOCKED;
        this.currentColumn = currentColumn != null ? currentColumn : 0;
    }

    /** 默认型号转筒：6 列 × 15 层 × 5 盘匣/层 × 12 槽。 */
    public static Drum standard() {
        return new Drum(6, 15, 5, 12, DrumStatus.LOCKED, 0);
    }

    /** 按设备几何定义构建转筒（取转筒相关维度）。 */
    public static Drum of(DeviceLayout layout) {
        DeviceLayout l = layout != null ? layout : DeviceLayout.standard();
        return new Drum(l.columns(), l.layers(), l.magazines(), l.slotsPerMagazine(), DrumStatus.LOCKED, 0);
    }

    /** 从持久化状态还原。 */
    public static Drum restore(int columns, int layers, int magazinesPerLayer, int slotsPerMagazine,
                               DrumStatus status, Integer currentColumn) {
        return new Drum(columns, layers, magazinesPerLayer, slotsPerMagazine, status, currentColumn);
    }

    /** 盘匣总数 = 列 × 层 × 每层盘匣数（默认 6×15×5 = 450）。 */
    public int magazineCount() {
        return columns * layers * magazinesPerLayer;
    }

    /** 光盘位总数 = 盘匣总数 × 每匣槽位（默认 450×12 = 5400）。 */
    public int discCapacity() {
        return magazineCount() * slotsPerMagazine;
    }

    /**
     * 旋转到目标列对准机械手；返回旋转前的列。
     * <p>不发布领域事件——由聚合根依据返回值发布 {@code DrumRotatedEvent}。</p>
     */
    public int rotateTo(Integer targetColumn) {
        if (targetColumn == null || targetColumn < 0 || targetColumn >= columns) {
            throw new IllegalArgumentException("非法列号: " + targetColumn + "（有效范围 0.." + (columns - 1) + "）");
        }
        int from = currentColumn != null ? currentColumn : 0;
        this.status = DrumStatus.ROTATING;
        this.currentColumn = targetColumn;
        this.status = DrumStatus.LOCKED;
        return from;
    }

    /** 当前列是否已对准机械手。 */
    public boolean isAlignedTo(Integer column) {
        return currentColumn != null && currentColumn.equals(column);
    }
}
