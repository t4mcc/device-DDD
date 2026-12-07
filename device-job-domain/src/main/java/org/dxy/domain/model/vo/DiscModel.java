package org.dxy.domain.model.vo;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 光盘型号目录：人工选择型号，标称容量、盘面数量和单面可写容量都由型号推导。
 * <p>单面盘只有 A 面；双面盘有 A/B 两面，每面容量均分。</p>
 */
@Getter
public enum DiscModel {

    /** CD-R 700MB */
    CD_R("CD_R", 700_000_000L, 660_000_000L, 1),

    /** DVD-R 4.7GB */
    DVD_R("DVD_R", 4_700_000_000L, 4_400_000_000L, 1),

    /** DVD-R 双层 8.5GB */
    DVD_R_DL("DVD_R_DL", 8_500_000_000L, 8_000_000_000L, 1),

    /** BD-R 单层 25GB */
    BD_R_25G("BD_R_25G", 25_000_000_000L, 22_000_000_000L, 1),

    /** BD-R 双层 50GB */
    BD_R_50G("BD_R_50G", 50_000_000_000L, 45_000_000_000L, 1),

    /** BD-R 三层 100GB */
    BD_R_100G("BD_R_100G", 100_000_000_000L, 90_000_000_000L, 1),

    /** BD-R 双面 200GB，每面 100GB */
    BD_R_200G("BD_R_200G", 200_000_000_000L, 180_000_000_000L, 2),

    /** BD-RE 单层 25GB */
    BD_RE_25G("BD_RE_25G", 25_000_000_000L, 22_000_000_000L, 1),

    /** BD-RE 双层 50GB */
    BD_RE_50G("BD_RE_50G", 50_000_000_000L, 45_000_000_000L, 1);

    /** 型号 */
    private final String model;
    /** 整盘标称容量（字节） */
    private final long capacity;
    /** 整盘实际可写容量（字节） */
    private final long usableCapacity;
    /** 盘面数量：1 或 2 */
    private final int sideCount;

    DiscModel(String model, long capacity, long usableCapacity) {
        this(model, capacity, usableCapacity, 1);
    }

    DiscModel(String model, long capacity, long usableCapacity, int sideCount) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("标称容量必须大于0: " + model);
        }
        if (usableCapacity <= 0) {
            throw new IllegalArgumentException("实际可写容量必须大于0: " + model);
        }
        if (usableCapacity > capacity) {
            throw new IllegalArgumentException("实际可写容量不能大于标称容量: " + model);
        }
        if (sideCount < 1 || sideCount > 2) {
            throw new IllegalArgumentException("盘面数量只能是 1 或 2: " + model);
        }
        if (capacity % sideCount != 0 || usableCapacity % sideCount != 0) {
            throw new IllegalArgumentException("容量必须能按盘面均分: " + model);
        }
        this.model = model;
        this.capacity = capacity;
        this.usableCapacity = usableCapacity;
        this.sideCount = sideCount;
    }

    /** 是否双面盘。 */
    public boolean isDoubleSided() {
        return sideCount > 1;
    }

    /** 单面标称容量（字节）。 */
    public long capacityPerSide() {
        return capacity / sideCount;
    }

    /** 单面实际可写容量（字节）。 */
    public long usableCapacityPerSide() {
        return usableCapacity / sideCount;
    }

    /** 该型号对应的盘面清单。 */
    public List<SideType> sides() {
        return isDoubleSided() ? List.of(SideType.A, SideType.B) : List.of(SideType.A);
    }

    /**
     * 按型号解析；型号为空或未知时返回 null。
     */
    public static DiscModel fromModelOrNull(String model) {
        if (model == null || model.isBlank()) {
            return null;
        }
        String normalized = model.trim();
        return Arrays.stream(values())
                .filter(candidate -> candidate.model.equalsIgnoreCase(normalized)
                        || candidate.name().equalsIgnoreCase(normalized))
                .findFirst()
                .orElse(null);
    }

    /**
     * 按型号解析；型号为空或未知时拒绝。
     */
    public static DiscModel fromModel(String model) {
        DiscModel discModel = fromModelOrNull(model);
        if (discModel == null) {
            throw new IllegalArgumentException("不支持的光盘型号: " + model
                    + "（支持: " + supportedModels() + "）");
        }
        return discModel;
    }

    /** 支持的型号列表，用于错误提示。 */
    public static String supportedModels() {
        return Arrays.stream(values()).map(DiscModel::getModel).collect(Collectors.joining("/"));
    }
}
