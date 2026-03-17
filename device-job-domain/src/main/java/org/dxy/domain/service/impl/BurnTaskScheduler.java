package org.dxy.domain.service.impl;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.DeviceResourceAggregate;
import org.dxy.domain.model.aggregate.TaskAggregate;
import org.dxy.domain.service.TaskScheduler;
import org.dxy.domain.port.repository.ResourceRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.springframework.stereotype.Service;

import java.util.List;

import static org.dxy.type.constant.ResourceType.*;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/24 23:45
 */
@Service
@RequiredArgsConstructor
public class BurnTaskScheduler implements TaskScheduler {

    private final ResourceRepository resourceRepository;
    private final TaskRepository taskRepository;


    public boolean canSchedule(TaskAggregate taskAggregate) {
//        ResourceRequirement req = task.requiredResources();
//
//        return resourceRepository.countIdle(DISC) >= req.requiredBlankDiscs()
//                && resourceRepository.countIdle(ResourceType.DRIVE) >= req.requiredDrives()
//                && resourceRepository.countIdle(ResourceType.ROBOT) >= req.requiredRobots();
        return true;
    }


    @Override
    public void schedule(TaskAggregate taskAggregate) {
        if (!canSchedule(taskAggregate)) {
            throw new IllegalStateException("当前资源不足，无法执行刻录任务");
        }

        // 1. 挑选资源
        DeviceResourceAggregate disc = resourceRepository.findOneIdle(DISC);
        DeviceResourceAggregate drive = resourceRepository.findOneIdle(DRIVE);
        DeviceResourceAggregate robot = resourceRepository.findOneIdle(ROBOT);

//        // 2. 占用
//        disc.occupy(task.getId());
//        drive.occupy(task.getId());
//        robot.occupy(task.getId());

        // 3. 保存
        resourceRepository.saveAll(List.of(disc, drive, robot));

        // 4. 推进任务状态
//        task.start();
    }
}
