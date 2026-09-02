package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.Move;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MoveId;
import org.dxy.type.constant.MoveStatus;
import org.dxy.type.constant.MoveStep;
import org.dxy.type.po.MovePO;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface MoveConverter {

    default MovePO toPO(Move move) {
        if (move == null) return null;
        return MovePO.builder()
                .id(move.getMoveId() != null ? move.getMoveId().value() : null)
                .currentStep(move.getCurrentStep() != null ? move.getCurrentStep().name() : null)
                .status(move.getStatus() != null ? move.getStatus().name() : null)
                .discId(move.getDiscId() != null ? move.getDiscId().value() : null)
                .driveId(move.getDriveId() != null ? move.getDriveId().value() : null)
                .errorCode(move.getErrorCode())
                .errorReason(move.getErrorReason())
                .build();
    }

    default Move toDomain(MovePO po) {
        if (po == null) return null;
        return Move.builder()
                .moveId(po.getId() != null ? MoveId.of(po.getId()) : null)
                .currentStep(po.getCurrentStep() != null ? MoveStep.valueOf(po.getCurrentStep()) : null)
                .status(po.getStatus() != null ? MoveStatus.valueOf(po.getStatus()) : null)
                .discId(po.getDiscId() != null ? DiscId.of(po.getDiscId()) : null)
                .driveId(po.getDriveId() != null ? DriveId.of(po.getDriveId()) : null)
                .errorCode(po.getErrorCode())
                .errorReason(po.getErrorReason())
                .build();
    }
}
