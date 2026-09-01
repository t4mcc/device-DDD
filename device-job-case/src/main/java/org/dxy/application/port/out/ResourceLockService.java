package org.dxy.application.port.out;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/20 22:51
 */
public interface ResourceLockService {
    boolean tryLockDrive(Long driveId);

    void unlockDrive(Long driveId);

}
