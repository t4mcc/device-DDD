package org.dxy.cases.logicaldisc;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.LogicalDisc;
import org.dxy.domain.model.vo.LogicalDiscStatus;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.port.repository.LogicalDiscRepository;
import org.dxy.type.vo.LogicalDiscVO;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 逻辑盘只读查询：不改变状态，不触发选盘/刻录。
 */
@Component
@RequiredArgsConstructor
public class LogicalDiscQueryService {

    private final LogicalDiscRepository logicalDiscRepository;

    public LogicalDiscVO getById(Long logicalDiscId) {
        if (logicalDiscId == null) {
            return null;
        }
        return logicalDiscRepository.findById(LogicalDiscId.builder().value(logicalDiscId).build())
                .map(this::toVO)
                .orElse(null);
    }

    public List<LogicalDiscVO> list(String status) {
        List<LogicalDisc> discs;
        if (status == null || status.isBlank()) {
            discs = logicalDiscRepository.findAll();
        } else {
            discs = logicalDiscRepository.findByStatus(LogicalDiscStatus.valueOf(status));
        }
        return discs.stream().map(this::toVO).toList();
    }

    private LogicalDiscVO toVO(LogicalDisc disc) {
        return LogicalDiscVO.builder()
                .logicalDiscId(disc.getLogicalDiscId().value())
                .strategyId(disc.getStrategyId() != null ? disc.getStrategyId().value() : null)
                .deviceId(disc.getDeviceId() != null ? disc.getDeviceId().value() : null)
                .discModel(disc.getDiscModel() != null ? disc.getDiscModel().getModel() : null)
                .burnMode(disc.getBurnMode() != null ? disc.getBurnMode().name() : null)
                .cleanMode(disc.getCleanMode() != null ? disc.getCleanMode().name() : null)
                .migrateReturnMode(disc.getMigrateReturnMode() != null
                        ? disc.getMigrateReturnMode().name() : null)
                .status(disc.getStatus() != null ? disc.getStatus().name() : null)
                .capacityBytes(disc.getCapacityBytes())
                .usedBytes(disc.getUsedBytes())
                .fileCount(disc.getFileCount())
                .discId(disc.getDiscId() != null ? disc.getDiscId().value() : null)
                .burnTaskId(disc.getBurnTaskId() != null ? disc.getBurnTaskId().value() : null)
                .errorCode(disc.getErrorCode())
                .errorReason(disc.getErrorReason())
                .build();
    }
}
