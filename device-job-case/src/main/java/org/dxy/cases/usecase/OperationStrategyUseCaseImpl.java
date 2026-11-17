package org.dxy.cases.usecase;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.port.in.command.OperationStrategyUseCase;
import org.dxy.domain.command.strategy.CreateOperationStrategyCommand;
import org.dxy.domain.command.strategy.UpdateOperationStrategyCommand;
import org.dxy.domain.exception.DomainException;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.OperationStrategy;
import org.dxy.domain.model.vo.BurnMode;
import org.dxy.domain.model.vo.BurnPolicy;
import org.dxy.domain.model.vo.CleanPolicy;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.id.BucketId;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.StrategyId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.BucketRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.LogicalDiscRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.port.repository.OperationStrategyRepository;
import org.dxy.domain.service.StrategyMagazineService;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 作业策略配置用例。
 */
@Component
@RequiredArgsConstructor
public class OperationStrategyUseCaseImpl implements OperationStrategyUseCase {

    private final OperationStrategyRepository strategyRepository;
    private final LogicalDiscRepository logicalDiscRepository;
    private final BucketRepository bucketRepository;
    private final StrategyMagazineService strategyMagazineService;
    private final DeviceRepository deviceRepository;
    private final MagazineRepository magazineRepository;
    private final IdGenerator idGenerator;

    @Override
    @Transactional
    public StrategyId create(CreateOperationStrategyCommand command) {
        require(command.bucketId(), "缺少文件桶ID");
        require(command.deviceId(), "缺少设备ID");
        require(command.discModel(), "缺少光盘型号");
        require(command.burnPolicy(), "缺少刻录策略");
        require(command.cleanPolicy(), "缺少清理策略");
        require(command.migrateReturnMode(), "缺少回迁模式");
        if (command.magazineIds() == null || command.magazineIds().isEmpty()) {
            throw new IllegalArgumentException("创建策略时必须至少绑定一个盘匣");
        }
        if (bucketRepository.getById(command.bucketId()) == null) {
            throw new IllegalArgumentException("文件桶不存在: " + command.bucketId().value());
        }
        if (strategyRepository.existsByBucketId(command.bucketId())) {
            throw new DomainException("文件桶已绑定策略: " + command.bucketId().value());
        }
        if (deviceRepository.getById(command.deviceId()) == null) {
            throw new IllegalArgumentException("设备不存在: " + command.deviceId().value());
        }
        List<Magazine> magazines = command.magazineIds().stream()
                .map(magazineId -> {
                    Magazine magazine = magazineRepository.getById(magazineId);
                    if (magazine == null) {
                        throw new IllegalArgumentException("盘匣不存在: " + magazineId.value());
                    }
                    return magazine;
                })
                .toList();
        validateBurnCron(command.burnPolicy());
        validateCleanCron(command.cleanPolicy());

        StrategyId strategyId = StrategyId.builder().value(idGenerator.generateId()).build();
        OperationStrategy strategy = OperationStrategy.create(
                strategyId,
                command.bucketId(),
                command.deviceId(),
                command.discModel(),
                command.magazineIds(),
                command.burnPolicy(),
                command.cleanPolicy(),
                command.migrateReturnMode());
        for (Magazine magazine : magazines) {
            strategyMagazineService.validateBinding(strategy, magazine);
        }
        strategyRepository.save(strategy);
        updateSchedule(strategy);
        return strategyId;
    }

    @Override
    @Transactional
    public void update(UpdateOperationStrategyCommand command) {
        if (command.strategyId() == null) {
            throw new IllegalArgumentException("缺少策略ID");
        }
        // 锁定策略行：与入盘创建逻辑盘互斥，避免“检查后又被创建逻辑盘”的竞态
        OperationStrategy strategy = strategyRepository.getByIdForUpdate(command.strategyId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "策略不存在: " + command.strategyId().value()));
        if (logicalDiscRepository.existsByStrategyId(command.strategyId())) {
            throw new DomainException("策略已产生逻辑盘，配置已冻结，不能修改");
        }
        if (command.magazineIds() == null || command.magazineIds().isEmpty()) {
            throw new IllegalArgumentException("策略必须至少绑定一个盘匣");
        }
        List<Magazine> magazines = command.magazineIds().stream()
                .map(magazineId -> {
                    Magazine magazine = magazineRepository.getById(magazineId);
                    if (magazine == null) {
                        throw new IllegalArgumentException("盘匣不存在: " + magazineId.value());
                    }
                    return magazine;
                })
                .toList();
        DeviceId deviceId = command.deviceId() != null ? command.deviceId() : strategy.getDeviceId();
        DiscModel discModel = command.discModel() != null ? command.discModel() : strategy.getDiscModel();
        if (command.deviceId() != null && deviceRepository.getById(deviceId) == null) {
            throw new IllegalArgumentException("设备不存在: " + deviceId.value());
        }
        validateBurnCron(command.burnPolicy());
        validateCleanCron(command.cleanPolicy());
        strategy.update(deviceId, discModel, command.magazineIds(),
                command.burnPolicy(), command.cleanPolicy(), command.migrateReturnMode());
        // 策略设备可能已变化，盘匣校验必须基于更新后的设备
        for (Magazine magazine : magazines) {
            strategyMagazineService.validateBinding(strategy, magazine);
        }
        strategyRepository.save(strategy);
        updateSchedule(strategy);
    }

    @Override
    public OperationStrategy get(StrategyId strategyId) {
        return requireStrategy(strategyId);
    }

    @Override
    public Optional<OperationStrategy> findByBucket(BucketId bucketId) {
        return strategyRepository.getOneByBucketId(bucketId);
    }

    @Override
    public List<OperationStrategy> list() {
        return strategyRepository.list();
    }

    private OperationStrategy requireStrategy(StrategyId strategyId) {
        if (strategyId == null) {
            throw new IllegalArgumentException("缺少策略ID");
        }
        OperationStrategy strategy = strategyRepository.getById(strategyId);
        if (strategy == null) {
            throw new IllegalArgumentException("策略不存在: " + strategyId.value());
        }
        return strategy;
    }

    private void updateSchedule(OperationStrategy strategy) {
        LocalDateTime now = LocalDateTime.now();
        strategyRepository.updateNextRuns(
                strategy.getStrategyId(),
                strategy.getBurnPolicy().isScheduled()
                        ? nextRun(strategy.getBurnPolicy().cron(), now) : null,
                strategy.getCleanPolicy().isScheduled()
                        ? nextRun(strategy.getCleanPolicy().cron(), now) : null);
    }

    private LocalDateTime nextRun(String cron, LocalDateTime now) {
        return CronExpression.parse(cron).next(now);
    }

    private void validateBurnCron(BurnPolicy burnPolicy) {
        if (burnPolicy == null) {
            return;
        }
        if (burnPolicy.isScheduled()) {
            try {
                CronExpression.parse(burnPolicy.cron());
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("定时刻录 cron 非法: " + burnPolicy.cron(), ex);
            }
        }
    }

    private void validateCleanCron(CleanPolicy cleanPolicy) {
        if (cleanPolicy == null) {
            return;
        }
        if (cleanPolicy.isScheduled()) {
            try {
                CronExpression.parse(cleanPolicy.cron());
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("定时清理 cron 非法: " + cleanPolicy.cron(), ex);
            }
        }
    }

    private void require(Object value, String message) {
        if (value == null) {
            throw new IllegalArgumentException(message);
        }
    }
}
