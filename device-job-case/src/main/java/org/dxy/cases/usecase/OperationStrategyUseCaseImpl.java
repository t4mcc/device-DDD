package org.dxy.cases.usecase;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.port.in.command.OperationStrategyUseCase;
import org.dxy.domain.command.strategy.CreateOperationStrategyCommand;
import org.dxy.domain.command.strategy.UpdateOperationStrategyCommand;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.OperationStrategy;
import org.dxy.domain.model.vo.BurnMode;
import org.dxy.domain.model.vo.CleanMode;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.StrategyId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.port.repository.OperationStrategyRepository;
import org.dxy.domain.service.StrategyMagazineService;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 作业策略配置用例。
 */
@Component
@RequiredArgsConstructor
public class OperationStrategyUseCaseImpl implements OperationStrategyUseCase {

    private final OperationStrategyRepository strategyRepository;
    private final StrategyMagazineService strategyMagazineService;
    private final DeviceRepository deviceRepository;
    private final MagazineRepository magazineRepository;
    private final IdGenerator idGenerator;

    @Override
    @Transactional
    public StrategyId create(CreateOperationStrategyCommand command) {
        require(command.deviceId(), "缺少设备ID");
        require(command.discModel(), "缺少光盘型号");
        require(command.burnMode(), "缺少刻录模式");
        require(command.cleanMode(), "缺少清理模式");
        require(command.migrateReturnMode(), "缺少回迁模式");
        if (command.magazineIds() == null || command.magazineIds().isEmpty()) {
            throw new IllegalArgumentException("创建策略时必须至少绑定一个盘匣");
        }
        if (deviceRepository.load(command.deviceId()) == null) {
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
        validateCron(command.burnMode(), command.burnCron(), "定时刻录");
        validateCron(command.cleanMode(), command.cleanCron(), "定时清理");

        StrategyId strategyId = StrategyId.builder().value(idGenerator.generateId()).build();
        OperationStrategy strategy = OperationStrategy.create(
                strategyId,
                command.deviceId(),
                command.discModel(),
                command.magazineIds(),
                command.burnMode(),
                command.burnCron(),
                command.cleanMode(),
                command.cleanCron(),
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
        OperationStrategy strategy = requireStrategy(command.strategyId());
        validateCron(command.burnMode(), command.burnCron(), "定时刻录");
        validateCron(command.cleanMode(), command.cleanCron(), "定时清理");
        strategy.update(command.burnMode(), command.burnCron(),
                command.cleanMode(), command.cleanCron(), command.migrateReturnMode());
        strategyRepository.save(strategy);
        updateSchedule(strategy);
    }

    @Override
    @Transactional
    public void bindMagazine(StrategyId strategyId, MagazineId magazineId) {
        OperationStrategy strategy = requireStrategy(strategyId);
        require(magazineId, "缺少盘匣ID");
        Magazine magazine = magazineRepository.getById(magazineId);
        if (magazine == null) {
            throw new IllegalArgumentException("盘匣不存在: " + magazineId.value());
        }
        strategyMagazineService.validateBinding(strategy, magazine);
        strategy.bindMagazine(magazineId);
        strategyRepository.save(strategy);
    }

    @Override
    @Transactional
    public void unbindMagazine(StrategyId strategyId, MagazineId magazineId) {
        OperationStrategy strategy = requireStrategy(strategyId);
        require(magazineId, "缺少盘匣ID");
        strategy.unbindMagazine(magazineId);
        strategyRepository.save(strategy);
    }

    @Override
    public List<MagazineId> listMagazines(StrategyId strategyId) {
        return List.copyOf(requireStrategy(strategyId).getMagazineIds());
    }

    @Override
    public OperationStrategy get(StrategyId strategyId) {
        return requireStrategy(strategyId);
    }

    @Override
    public List<OperationStrategy> list() {
        return strategyRepository.findAll();
    }

    private OperationStrategy requireStrategy(StrategyId strategyId) {
        if (strategyId == null) {
            throw new IllegalArgumentException("缺少策略ID");
        }
        return strategyRepository.findById(strategyId)
                .orElseThrow(() -> new IllegalArgumentException("策略不存在: " + strategyId.value()));
    }

    private void updateSchedule(OperationStrategy strategy) {
        LocalDateTime now = LocalDateTime.now();
        strategyRepository.updateNextRuns(
                strategy.getStrategyId(),
                strategy.getBurnMode() == BurnMode.SCHEDULED ? nextRun(strategy.getBurnCron(), now) : null,
                strategy.getCleanMode() == CleanMode.SCHEDULED ? nextRun(strategy.getCleanCron(), now) : null);
    }

    private LocalDateTime nextRun(String cron, LocalDateTime now) {
        return CronExpression.parse(cron).next(now);
    }

    private void validateCron(Object mode, String cron, String label) {
        boolean scheduled = mode == BurnMode.SCHEDULED || mode == CleanMode.SCHEDULED;
        if (scheduled) {
            if (cron == null || cron.isBlank()) {
                throw new IllegalArgumentException(label + "必须配置 cron");
            }
            try {
                CronExpression.parse(cron);
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException(label + " cron 非法: " + cron, ex);
            }
        }
    }

    private void require(Object value, String message) {
        if (value == null) {
            throw new IllegalArgumentException(message);
        }
    }
}
