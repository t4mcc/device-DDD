package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.model.vo.BurnPolicy;
import org.dxy.domain.model.vo.CleanPolicy;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.MigrateReturnMode;
import org.dxy.domain.model.vo.id.BucketId;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.StrategyId;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 聚合根：作业策略。
 * <p>策略归属一个文件桶（1:1），绑定设备，固定一种光盘型号，持有盘匣集合，
 * 并配置刻录、清理和回迁行为。创建策略时必须至少绑定一个盘匣。
 * 策略一旦产生逻辑盘即冻结配置；逻辑盘只保存 {@code strategyId}，
 * 执行时按 {@code strategyId} 读取策略配置和盘匣集合。</p>
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class OperationStrategy extends Aggregate {

    /** 策略ID */
    private StrategyId strategyId;
    /** 策略所属文件桶；与文件桶 1:1，创建后不可修改 */
    private BucketId bucketId;
    /** 策略所属设备；绑定的盘匣必须与该设备一致 */
    private DeviceId deviceId;
    /** 策略固定的光盘型号；决定选盘型号和逻辑盘目标容量 */
    private DiscModel discModel;
    /** 策略绑定的盘匣集合；创建时必须至少绑定一个，后续可增删 */
    private Set<MagazineId> magazineIds;
    /** 刻录模式与 cron */
    private BurnPolicy burnPolicy;
    /** 清理模式与 cron */
    private CleanPolicy cleanPolicy;
    /** 回迁还盘模式：还盘 / 不还盘 */
    private MigrateReturnMode migrateReturnMode;

    /**
     * 创建策略。
     * <p>创建时必须归属一个文件桶、至少绑定一个盘匣；设备、型号和业务模式都不能为空。</p>
     */
    public static OperationStrategy create(StrategyId strategyId,
                                           BucketId bucketId,
                                           DeviceId deviceId,
                                           DiscModel discModel,
                                           Set<MagazineId> magazineIds,
                                           BurnPolicy burnPolicy,
                                           CleanPolicy cleanPolicy,
                                           MigrateReturnMode migrateReturnMode) {
        if (bucketId == null) {
            throw new IllegalArgumentException("策略必须归属一个文件桶");
        }
        OperationStrategy strategy = OperationStrategy.builder()
                .strategyId(strategyId)
                .bucketId(bucketId)
                .deviceId(deviceId)
                .discModel(discModel)
                .magazineIds(new LinkedHashSet<>(magazineIds))
                .burnPolicy(burnPolicy)
                .cleanPolicy(cleanPolicy)
                .migrateReturnMode(migrateReturnMode)
                .build();
        strategy.validate();
        return strategy;
    }

    /**
     * 从持久化状态还原策略。
     * <p>盘匣集合由仓储单独加载后传入。</p>
     */
    public static OperationStrategy load(StrategyId strategyId,
                                         BucketId bucketId,
                                         DeviceId deviceId,
                                         DiscModel discModel,
                                         Set<MagazineId> magazineIds,
                                         BurnPolicy burnPolicy,
                                         CleanPolicy cleanPolicy,
                                         MigrateReturnMode migrateReturnMode) {
        OperationStrategy strategy = OperationStrategy.builder()
                .strategyId(strategyId)
                .bucketId(bucketId)
                .deviceId(deviceId)
                .discModel(discModel)
                .magazineIds(magazineIds != null ? new LinkedHashSet<>(magazineIds) : new LinkedHashSet<>())
                .burnPolicy(burnPolicy)
                .cleanPolicy(cleanPolicy)
                .migrateReturnMode(migrateReturnMode)
                .build();
        strategy.validate();
        return strategy;
    }

    /** 整体替换策略业务配置和盘匣集合；仅在策略尚未产生逻辑盘时允许调用。 */
    public void update(DeviceId deviceId,
                       DiscModel discModel,
                       Set<MagazineId> magazineIds,
                       BurnPolicy burnPolicy,
                       CleanPolicy cleanPolicy,
                       MigrateReturnMode migrateReturnMode) {
        this.deviceId = deviceId;
        this.discModel = discModel;
        this.magazineIds = magazineIds == null ? new LinkedHashSet<>() : new LinkedHashSet<>(magazineIds);
        this.burnPolicy = burnPolicy;
        this.cleanPolicy = cleanPolicy;
        this.migrateReturnMode = migrateReturnMode;
        validate();
    }

    /** 对外只读的盘匣集合。 */
    public Set<MagazineId> getMagazineIds() {
        return Collections.unmodifiableSet(magazineIds);
    }

    /** 逻辑盘目标容量：型号单面实际可写容量。 */
    public long targetCapacityBytes() {
        return discModel.usableCapacityPerSide();
    }

    private void validate() {
        if (strategyId == null) {
            throw new IllegalArgumentException("策略ID不能为空");
        }
        if (deviceId == null) {
            throw new IllegalArgumentException("策略必须绑定设备");
        }
        if (discModel == null) {
            throw new IllegalArgumentException("策略必须固定一种光盘型号");
        }
        if (magazineIds == null || magazineIds.isEmpty()) {
            throw new IllegalArgumentException("策略必须至少绑定一个盘匣");
        }
        if (burnPolicy == null || cleanPolicy == null || migrateReturnMode == null) {
            throw new IllegalArgumentException("策略业务模式不能为空");
        }
        if (targetCapacityBytes() <= 0) {
            throw new IllegalArgumentException("策略目标容量必须大于0");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    /** 是否已绑定文件桶；历史数据可能为空。 */
    public boolean hasBucket() {
        return bucketId != null;
    }
}
