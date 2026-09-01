package org.dxy.application.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.in.query.GetBurnStatusUseCase;
import org.dxy.domain.model.aggregate.Burn;
import org.dxy.domain.model.vo.id.BurnId;
import org.dxy.domain.port.repository.BurnRepository;
import org.dxy.type.dto.device.BurnResult;
import org.dxy.type.dto.device.GetBurnStatusInput;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class GetBurnStatusUseCaseImpl implements GetBurnStatusUseCase {

    private final BurnRepository burnRepository;

    @Override
    public BurnResult execute(GetBurnStatusInput input) {
        BurnId burnId = BurnId.of(input.getBurnId());
        Burn burn = burnRepository.getById(burnId);

        return BurnResult.builder()
                .burnId(burn.getBurnId().value())
                .step(burn.getCurrentStep().name())
                .status(burn.getStatus().name())
                .discId(burn.getDiscId() != null ? burn.getDiscId().value() : null)
                .driveId(burn.getDriveId() != null ? burn.getDriveId().value() : null)
                .errorCode(burn.getErrorCode())
                .errorReason(burn.getErrorReason())
                .build();
    }
}
