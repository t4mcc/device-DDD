package org.dxy.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.*;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.SlotId;
import org.dxy.domain.port.RobotArmControl;
import org.dxy.domain.port.repository.*;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * @ description: 光盘移动服务
 * @ author: dxy
 * @ createTime: 2026/3/12 21:02
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DiscMoveDomainService {
    private final DiscRepository discRepository;
    private final DriveRepository driveRepository;
    private final TaskRepository taskRepository;


    public boolean tryAllocateResources(BurnTask task) {
        Disc disc = discRepository.findAndLockBlankDisc(d -> d.allocateToTask(task.getTaskId()));
        if (disc == null) return false;

        Drive drive = driveRepository.findAndLockIdleDrive(d -> d.allocateToTask(task.getTaskId()));
        if (drive == null) {
            // 释放之前锁的光盘
            disc.release();
            discRepository.update(disc);
            return false;
        }

        task.assignResources(disc.getDiscId(), drive.getDriveId());
        taskRepository.update(task);
        return true;
    }




}
