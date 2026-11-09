package org.dxy.cases.logicaldisc;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.LogicalDisc;
import org.dxy.domain.model.aggregate.OperationStrategy;
import org.dxy.domain.model.vo.LogicalDiscStatus;
import org.dxy.domain.port.repository.LogicalDiscRepository;
import org.dxy.domain.port.repository.OperationStrategyRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 策略定时巡检：处理定时刻录和定时清理。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StrategyScheduleSweeper {

    private final OperationStrategyRepository strategyRepository;
    private final LogicalDiscRepository logicalDiscRepository;
    private final LogicalDiscBurnCoordinator burnCoordinator;
    private final StrategyCleanupCoordinator cleanupCoordinator;

    @Scheduled(fixedDelayString = "${device-job.strategy.sweep-interval-ms:30000}")
    public void sweep() {
        LocalDateTime now = LocalDateTime.now();
        for (OperationStrategy strategy : strategyRepository.findDueBurn(now)) {
            try {
                runBurn(strategy, now);
            } catch (RuntimeException ex) {
                log.error("[策略巡检] 定时刻录失败 | strategyId={}",
                        strategy.getStrategyId().value(), ex);
            }
        }
        for (OperationStrategy strategy : strategyRepository.findDueClean(now)) {
            try {
                runClean(strategy, now);
            } catch (RuntimeException ex) {
                log.error("[策略巡检] 定时清理失败 | strategyId={}",
                        strategy.getStrategyId().value(), ex);
            }
        }
    }

    private void runBurn(OperationStrategy strategy, LocalDateTime now) {
        strategyRepository.markBurnRun(strategy.getStrategyId(),
                next(strategy.getBurnPolicy().cron(), now));
        if (!logicalDiscRepository.findByStrategyIdAndStatus(
                strategy.getStrategyId(), LogicalDiscStatus.BURNING).isEmpty()) {
            log.info("[策略巡检] 上一轮刻录仍在执行，跳过 | strategyId={}",
                    strategy.getStrategyId().value());
            return;
        }
        for (LogicalDisc disc : logicalDiscRepository.findByStrategyIdAndStatus(
                strategy.getStrategyId(), LogicalDiscStatus.FULL)) {
            burnCoordinator.processFull(disc.getLogicalDiscId());
        }
    }

    private void runClean(OperationStrategy strategy, LocalDateTime now) {
        strategyRepository.markCleanRun(strategy.getStrategyId(),
                next(strategy.getCleanPolicy().cron(), now));
        cleanupCoordinator.cleanForStrategy(strategy);
    }

    private LocalDateTime next(String cron, LocalDateTime now) {
        return CronExpression.parse(cron).next(now);
    }
}
