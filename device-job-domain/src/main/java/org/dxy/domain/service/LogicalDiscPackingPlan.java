package org.dxy.domain.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 纯容量装箱计划；Bin 中的负索引表示新盘，非负索引表示已有盘。 */
public record LogicalDiscPackingPlan(List<Bin> bins) {

    public LogicalDiscPackingPlan {
        if (bins == null || bins.isEmpty()) {
            throw new IllegalArgumentException("装箱计划不能为空");
        }
        bins = List.copyOf(bins);
        validateUniqueIndexes(bins);
    }

    /** 校验计划是否恰好覆盖输入的每个文件块一次。 */
    public void validateCoverage(int blockCount) {
        if (blockCount <= 0) {
            throw new IllegalArgumentException("文件块数量必须大于0");
        }
        Set<Integer> indexes = new HashSet<>();
        for (Bin bin : bins) {
            for (Integer index : bin.blockIndexes()) {
                if (index == null || index < 0 || index >= blockCount || !indexes.add(index)) {
                    throw new IllegalArgumentException("装箱计划中的文件块索引无效或重复: " + index);
                }
            }
        }
        if (indexes.size() != blockCount) {
            throw new IllegalArgumentException("装箱计划未覆盖全部文件块");
        }
    }

    private static void validateUniqueIndexes(List<Bin> bins) {
        Set<Integer> indexes = new HashSet<>();
        for (Bin bin : bins) {
            for (Integer index : bin.blockIndexes()) {
                if (index == null || index < 0 || !indexes.add(index)) {
                    throw new IllegalArgumentException("装箱计划中的文件块索引无效或重复: " + index);
                }
            }
        }
    }

    public record Bin(int existingDiscIndex, List<Integer> blockIndexes, long remainingBytes) {
        public Bin {
            if (existingDiscIndex < -1 || blockIndexes == null || blockIndexes.isEmpty() || remainingBytes < 0) {
                throw new IllegalArgumentException("装箱盘信息无效");
            }
            blockIndexes = List.copyOf(blockIndexes);
        }

        public boolean isNewDisc() {
            return existingDiscIndex < 0;
        }
    }
}
