package org.dxy.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Burn;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.vo.id.BurnId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.BurnRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class BurnDiscDomainService {

    private final BurnRepository burnRepository;
    private final DriveRepository driveRepository;
    private final DeviceExecution deviceExecution;

    /**
     * 刻录：加载 Burn / Drive 聚合，协调状态变更。
     *
     * @return 刻录结果，含更新后的聚合引用（供应用层发布领域事件）
     */
    public BurnResult burn(BurnId burnId, DiscId discId, DriveId driveId) {
        log.info("[BurnDomain] 刻录 | burnId={}, discId={}, driveId={}",
                burnId.value(), discId.value(), driveId.value());

        Burn process = burnRepository.getById(burnId);
        if (process == null) {
            log.warn("[BurnDomain] 未找到 Burn | burnId={}", burnId.value());
            return BurnResult.failed("PROCESS_NOT_FOUND", "burn process not found");
        }

        Drive drive = driveRepository.getById(driveId);

        DeviceResult result = deviceExecution.burn(burnId, discId, driveId);

        if (result.isSuccess()) {
            process.burn();
            burnRepository.update(process);

            log.info("[BurnDomain] 刻录成功 | burnId={}", burnId.value());
            return new BurnResult(result, process, drive);
        }

        log.warn("[BurnDomain] 刻录失败 | burnId={}, error={}", burnId.value(), result.getMessage());
        process.fail(result.getErrorCode(), result.getMessage());
        burnRepository.update(process);
        return new BurnResult(result, process, drive);
    }

    public record BurnResult(DeviceResult deviceResult, Burn process, Drive drive) {
        public static BurnResult failed(String code, String message) {
            return new BurnResult(DeviceResult.fail(code, message), null, null);
        }
    }
}
