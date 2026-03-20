package org.dxy.infrastructure.adapter;

import org.dxy.application.port.ResourceLockService;
import org.springframework.stereotype.Repository;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/21 0:56
 */
@Repository
public class ResourceLockServiceImpl implements ResourceLockService {

    @Override
    public boolean tryLockDrive(Long driveId) {
        return false;
    }

    @Override
    public void unlockDrive(Long driveId) {

    }
}
