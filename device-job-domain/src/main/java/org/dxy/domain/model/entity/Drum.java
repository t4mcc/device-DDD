package org.dxy.domain.model.entity;

import lombok.Getter;
import org.dxy.domain.event.device.DrumRotatedEvent;
import org.dxy.domain.exception.DomainException;
import org.dxy.domain.model.vo.MagazinePosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.DrumStatus;

import java.time.LocalDateTime;

/**
 * 转筒（设备聚合内的子实体）。
 * <p>结构：{@code columns} 列 × {@code layers} 层 × {@code magazinesPerLayer} 盘匣/层，
 * 默认 6 列 × 15 层 × 5 盘匣 = 450 个盘匣；每盘匣 {@code slotsPerMagazine} 槽位 → 5400 个光盘位。</p>
 * <p>只承载转筒自身的几何与运行态（{@code status}/{@code currentColumn}）；
 * 行为只改自身状态并返回领域事件，由聚合根统一发布。</p>
 */
@Getter
public class Drum {

    /** 列数（转筒圆周均分的列，列号 1 基） */
    private final int columns;
    /** 层数（垂直方向层号） */
    private final int layers;
    /** 每层盘匣数 */
    private final int magazinesPerLayer;
    /** 每个盘匣的槽位数 */
    private final int slotsPerMagazine;
    /** 转筒状态：旋转中 / 静止锁定 */
    private DrumStatus status;
    /** 当前对准机械手的列（1 基） */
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
        this.currentColumn = currentColumn != null ? currentColumn : 1;
    }

    /** 默认型号转筒：6 列 × 15 层 × 5 盘匣/层 × 12 槽。 */
    public static Drum standard() {
        return new Drum(6, 15, 5, 12, DrumStatus.LOCKED, 1);
    }

    /** 按几何维度构建转筒。 */
    public static Drum of(int columns, int layers, int magazinesPerLayer, int slotsPerMagazine) {
        return new Drum(columns, layers, magazinesPerLayer, slotsPerMagazine, DrumStatus.LOCKED, 1);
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
     * 解析当前列上的盘匣位置：一次完成转筒状态、当前列、层和盘匣位校验。
     * <p>转筒必须处于 {@link DrumStatus#LOCKED}，当前列必须在几何范围内；
     * 层号为 1 基，有效范围 {@code 1..layers}；盘匣号为层内盘匣号，
     * 有效范围 {@code 1..magazinesPerLayer}，不是全盘匣总数。</p>
     *
     * @param layer 层号（1 基）
     * @param magazineSlot  层内盘匣号（1 基）
     * @return 当前列上的盘匣位置（列号 1 基）
     */
    public MagazinePosition resolveCurrentMagazinePosition(Integer layer, Integer magazineSlot) {
        if (status != DrumStatus.LOCKED) {
            throw new DomainException("转筒未锁定，不能移动机械手: " + status);
        }
        if (currentColumn == null || currentColumn < 1 || currentColumn > columns) {
            throw new DomainException("转筒当前列无效: " + currentColumn);
        }
        if (layer == null || layer < 1 || layer > layers) {
            throw new IllegalArgumentException(
                    "机械手目标层号超出范围: " + layer + "（有效范围 1.." + layers + "）");
        }
        if (magazineSlot == null || magazineSlot < 1 || magazineSlot > magazinesPerLayer) {
            throw new IllegalArgumentException(
                    "机械手目标盘匣位超出范围: " + magazineSlot + "（有效范围 1.." + magazinesPerLayer + "）");
        }
        return new MagazinePosition(currentColumn, layer, magazineSlot);
    }

    /**
     * 校验转筒旋转目标列。
     *
     * @param targetColumn 目标列（1 基）
     */
    public void validateRotation(Integer targetColumn) {
        if (targetColumn == null || targetColumn < 1 || targetColumn > columns) {
            throw new IllegalArgumentException("非法列号: " + targetColumn + "（有效范围 1.." + columns + "）");
        }
    }

    /**
     * 旋转到目标列对准机械手，返回转筒旋转领域事件。
     * <p>只改自身状态并返回事件，由聚合根统一发布。</p>
     */
    public DrumRotatedEvent rotateTo(DeviceId deviceId, TaskId taskId, Integer targetColumn) {
        validateRotation(targetColumn);
        int from = currentColumn != null ? currentColumn : 1;
        this.status = DrumStatus.ROTATING;
        this.currentColumn = targetColumn;
        this.status = DrumStatus.LOCKED;
        return DrumRotatedEvent.builder()
                .deviceId(deviceId)
                .taskId(taskId)
                .fromColumn(from)
                .toColumn(targetColumn)
                .rotatedTime(LocalDateTime.now())
                .build();
    }

    /** 当前列是否已对准机械手。 */
    public boolean isAlignedTo(Integer column) {
        return currentColumn != null && currentColumn.equals(column);
    }
}
