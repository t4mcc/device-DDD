package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.model.vo.BurnMode;
import org.dxy.domain.model.vo.CleanMode;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.MigrateReturnMode;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.StrategyId;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 聚合根：作业策略。
 * <p>策略绑定设备，固定一种光盘型号，持有盘匣集合，并配置刻录、清理和回迁行为。
 * 创建策略时必须至少绑定一个盘匣。逻辑盘创建时只快照策略配置，不快照盘匣绑定；
 * 执行时按 {@code strategyId} 读取策略当前的盘匣集合选择资源。</p>
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class OperationStrategy extends Aggregate {

    /** 策略ID */
    private StrategyId strategyId;
    /** 策略所属设备；绑定的盘匣必须与该设备一致 */
    private DeviceId deviceId;
    /** 策略固定的光盘型号；决定选盘型号和逻辑盘目标容量 */
    private DiscModel discModel;
    /** 策略绑定的盘匣集合；创建时必须至少绑定一个，后续可增删 */
    private Set<MagazineId> magazineIds;
    /** 刻录模式：人工 / 满盘自动 / 定时 */
    private BurnMode burnMode;
    /** 定时刻录 cron；仅 SCHEDULED 模式使用 */
    private String burnCron;
    /** 清理模式：人工 / 刻录后 / 定时 */
    private CleanMode cleanMode;
    /** 定时清理 cron；仅 SCHEDULED 模式使用 */
    private String cleanCron;
    /** 回迁还盘模式：还盘 / 不还盘 */
    private MigrateReturnMode migrateReturnMode;

    /**
     * 创建策略。
     * <p>创建时必须至少绑定一个盘匣；设备、型号和业务模式都不能为空。</p>
     */
    public static OperationStrategy create(StrategyId strategyId,
                                           DeviceId deviceId,
                                           DiscModel discModel,
                                           Set<MagazineId> magazineIds,
                                           BurnMode burnMode, String burnCron,
                                           CleanMode cleanMode, String cleanCron,
                                           MigrateReturnMode migrateReturnMode) {
        if (magazineIds == null || magazineIds.isEmpty()) {
            throw new IllegalArgumentException("创建策略时必须至少绑定一个盘匣");
        }
        OperationStrategy strategy = OperationStrategy.builder()
                .strategyId(strategyId)
                .deviceId(deviceId)
                .discModel(discModel)
                .magazineIds(new LinkedHashSet<>(magazineIds))
                .burnMode(burnMode)
                .burnCron(burnCron)
                .cleanMode(cleanMode)
                .cleanCron(cleanCron)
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
                                         DeviceId deviceId,
                                         DiscModel discModel,
                                         Set<MagazineId> magazineIds,
                                         BurnMode burnMode, String burnCron,
                                         CleanMode cleanMode, String cleanCron,
                                         MigrateReturnMode migrateReturnMode) {
        OperationStrategy strategy = OperationStrategy.builder()
                .strategyId(strategyId)
                .deviceId(deviceId)
                .discModel(discModel)
                .magazineIds(magazineIds != null ? new LinkedHashSet<>(magazineIds) : new LinkedHashSet<>())
                .burnMode(burnMode)
                .burnCron(burnCron)
                .cleanMode(cleanMode)
                .cleanCron(cleanCron)
                .migrateReturnMode(migrateReturnMode)
                .build();
        strategy.validate();
        return strategy;
    }

    /** 修改策略业务配置；盘匣集合通过绑定/解绑方法单独维护。 */
    public void update(BurnMode burnMode, String burnCron,
                       CleanMode cleanMode, String cleanCron,
                       MigrateReturnMode migrateReturnMode) {
        this.burnMode = burnMode;
        this.burnCron = burnCron;
        this.cleanMode = cleanMode;
        this.cleanCron = cleanCron;
        this.migrateReturnMode = migrateReturnMode;
        validate();
    }

    /** 绑定一个盘匣；重复绑定同一盘匣幂等。 */
    public void bindMagazine(MagazineId magazineId) {
        if (magazineId == null) {
            throw new IllegalArgumentException("盘匣ID不能为空");
        }
        magazineIds.add(magazineId);
    }

    /** 解绑盘匣；策略必须至少保留一个盘匣。 */
    public void unbindMagazine(MagazineId magazineId) {
        if (magazineId == null) {
            return;
        }
        if (magazineIds.size() <= 1 && magazineIds.contains(magazineId)) {
            throw new IllegalArgumentException("策略至少保留一个盘匣");
        }
        magazineIds.remove(magazineId);
    }

    /** 对外只读的盘匣集合。 */
    public Set<MagazineId> getMagazineIds() {
        return Collections.unmodifiableSet(magazineIds);
    }

    /** 逻辑盘目标容量：型号实际可写容量。 */
    public long targetCapacityBytes() {
        return discModel.getUsableCapacity();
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
        if (burnMode == null || cleanMode == null || migrateReturnMode == null) {
            throw new IllegalArgumentException("策略业务模式不能为空");
        }
        if (burnMode == BurnMode.SCHEDULED && isBlank(burnCron)) {
            throw new IllegalArgumentException("定时刻录必须配置 cron");
        }
        if (cleanMode == CleanMode.SCHEDULED && isBlank(cleanCron)) {
            throw new IllegalArgumentException("定时清理必须配置 cron");
        }
        if (targetCapacityBytes() <= 0) {
            throw new IllegalArgumentException("策略目标容量必须大于0");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
