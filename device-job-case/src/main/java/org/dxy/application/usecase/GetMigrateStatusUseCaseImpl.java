package org.dxy.application.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.in.query.GetMigrateStatusUseCase;
import org.dxy.domain.model.aggregate.Migrate;
import org.dxy.domain.model.vo.id.MigrateId;
import org.dxy.domain.port.repository.MigrateRepository;
import org.dxy.type.dto.device.GetMigrateStatusInput;
import org.dxy.type.dto.device.MigrateResult;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class GetMigrateStatusUseCaseImpl implements GetMigrateStatusUseCase {

    private final MigrateRepository migrateRepository;

    @Override
    public MigrateResult execute(GetMigrateStatusInput input) {
        MigrateId migrateId = MigrateId.of(input.getMigrateId());
        Migrate migrate = migrateRepository.getById(migrateId);

        return MigrateResult.builder()
                .migrateId(migrate.getMigrateId().value())
                .step(migrate.getCurrentStep().name())
                .status(migrate.getStatus().name())
                .discId(migrate.getDiscId() != null ? migrate.getDiscId().value() : null)
                .driveId(migrate.getDriveId() != null ? migrate.getDriveId().value() : null)
                .errorCode(migrate.getErrorCode())
                .errorReason(migrate.getErrorReason())
                .build();
    }
}
