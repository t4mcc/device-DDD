package org.dxy.cases.policy;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.DiscSide;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DiscSideRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.springframework.stereotype.Component;

/**
 * 显式资源策略：指定光盘 + 指定光驱。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExplicitResourcePolicy {

    private final DiscRepository discRepository;
    private final DiscSideRepository discSideRepository;
    private final DriveRepository driveRepository;

    public boolean validate(DiscId discId, DriveId driveId) {
        if (discId != null) {
            Disc disc = discRepository.getById(discId);
            if (disc == null || !disc.hasRegisteredSpec() || !disc.isInLibrary()) {
                return false;
            }
            DiscSide side = discSideRepository.findByDiscIdAndSide(disc.getDiscId(), disc.getFaceUpSide());
            if (side == null || !side.isWritable()) {
                return false;
            }
        }
        if (driveId != null) {
            Drive drive = driveRepository.getById(driveId);
            if (drive == null || !drive.isIdle()) {
                return false;
            }
        }
        return discId != null && driveId != null;
    }

    public void apply(Task task, DiscId discId, DriveId driveId) {
        task.assignDiscAndDrive(discId, driveId);
    }
}
