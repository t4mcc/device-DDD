package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.repository.DriveRepository;
import org.springframework.stereotype.Repository;

import java.util.function.Consumer;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/12 22:39
 */

@Slf4j
@Repository
@RequiredArgsConstructor
public class DriveRepositoryImpl implements DriveRepository {

    @Override
    public Drive getById(DriveId driveId) {
        return null;
    }

    @Override
    public Drive findIdleDrive() {
        return null;
    }

    @Override
    public Drive findAndLockIdleDrive(Consumer<Drive> allocateAction) {
        return null;
    }

    @Override
    public void update(Drive drive) {

    }
}
