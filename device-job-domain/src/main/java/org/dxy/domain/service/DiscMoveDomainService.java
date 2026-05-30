package org.dxy.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.command.burn.ResourcesAllocatedCommand;
import org.dxy.domain.model.aggregate.*;
import org.dxy.domain.port.repository.*;
import org.springframework.stereotype.Component;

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

    public boolean tryAllocateResources(Task task) {

        log.info("开始分配资源, taskId={}", task.getTaskId());

        Disc disc = discRepository.findAndLockBlankDisc(
                d -> d.allocateToTask(task.getTaskId()));

        if (disc == null) {
            log.info("无可用光盘, taskId={}", task.getTaskId());
            return false;
        }

        Drive drive = driveRepository.findAndLockIdleDrive(
                d -> d.allocateToTask(task.getTaskId()));

        if (drive == null) {
            log.info("无可用光驱, taskId={}", task.getTaskId());

            disc.release();
            discRepository.update(disc);

            return false;
        }

        ResourcesAllocatedCommand command = ResourcesAllocatedCommand.builder()
                .driveId(drive.getDriveId())
                .discId(disc.getDiscId())
                .build();
        task.handle(command);

//        task.assignResources(
//                disc.getDiscId(),
//                drive.getDriveId());

        taskRepository.update(task);

        log.info("资源分配成功, taskId={}, discId={}, driveId={}",
                task.getTaskId(),
                disc.getDiscId(),
                drive.getDriveId());

        return true;
    }
}