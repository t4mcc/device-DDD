package org.dxy.domain.model.vo;

import lombok.Getter;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * 设备型号（PLC 上报的型号编码）及其默认布局配置。
 * <p>型号决定转筒几何（列/层/盘匣/槽位）与光驱数量；
 * 新增型号只需在此登记，无需改仓储/建档逻辑。</p>
 */
@Getter
public enum DeviceModel {

    /** 小型：4 列 × 10 层 × 3 盘匣/层 = 120 盘匣、1440 光盘位、2 光驱 */
    CDL_300("CDL-300", "小型", 4, 10, 3, 12, 2, AxisCalibration.standard()),

    /** 标准：6 列 × 15 层 × 5 盘匣/层 = 450 盘匣、5400 光盘位、4 光驱 */
    CDL_600("CDL-600", "标准", 6, 15, 5, 12, 4, AxisCalibration.standard()),

    /** 大型：8 列 × 15 层 × 6 盘匣/层 = 720 盘匣、8640 光盘位、6 光驱 */
    CDL_900("CDL-900", "大型", 8, 15, 6, 12, 6, AxisCalibration.standard());

    /** PLC 上报的型号编码 */
    private final String code;
    /** 展示名 */
    private final String label;
    /** 列数（转筒圆周均分，列号 0 基） */
    private final int columns;
    /** 层数 */
    private final int layers;
    /** 每层盘匣数 */
    private final int magazinesPerLayer;
    /** 每个盘匣的槽位数 */
    private final int slotsPerMagazine;
    /** 光驱数量 */
    private final int drives;
    /** Z 轴标定（由型号配置） */
    private final AxisCalibration calibration;

    DeviceModel(String code, String label, int columns, int layers,
                int magazinesPerLayer, int slotsPerMagazine, int drives,
                AxisCalibration calibration) {
        this.code = code;
        this.label = label;
        this.columns = columns;
        this.layers = layers;
        this.magazinesPerLayer = magazinesPerLayer;
        this.slotsPerMagazine = slotsPerMagazine;
        this.drives = drives;
        this.calibration = calibration != null ? calibration : AxisCalibration.standard();
    }

    /** 型号默认空间布局。 */
    public DeviceLayout layout() {
        return new DeviceLayout(columns, layers, magazinesPerLayer, slotsPerMagazine, drives);
    }

    /** 盘匣总数 = 列 × 层 × 每层盘匣数。 */
    public int magazineCount() {
        return columns * layers * magazinesPerLayer;
    }

    /** 光盘位总数 = 盘匣总数 × 每匣槽位。 */
    public int discCapacity() {
        return magazineCount() * slotsPerMagazine;
    }

    /**
     * 按 PLC 上报的型号编码解析（忽略首尾空白与大小写）。
     *
     * @throws IllegalArgumentException 编码为空或型号不支持
     */
    public static DeviceModel fromCode(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("PLC 未返回设备型号，无法建立设备档案");
        }
        String normalized = code.trim();
        return Arrays.stream(values())
                .filter(m -> m.code.equalsIgnoreCase(normalized))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "不支持的设备型号: " + code + "（支持: " + supportedCodes() + "）"));
    }

    /** 支持的型号编码列表，用于错误提示。 */
    public static String supportedCodes() {
        return Arrays.stream(values()).map(DeviceModel::getCode).collect(Collectors.joining("/"));
    }
}
