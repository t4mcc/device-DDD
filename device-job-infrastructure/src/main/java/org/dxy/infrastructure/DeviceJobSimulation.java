package org.dxy.infrastructure;

import org.dxy.domain.constant.Capability;
import org.dxy.domain.constant.ResourceStatus;
import org.dxy.domain.port.SchedulableResource;
import org.dxy.infrastructure.adapter.*;

import java.util.Optional;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/18 17:59
 */
public class DeviceJobSimulation {

    public static void main(String[] args) {
        SchedulerPool pool = new SchedulerPool();

        // 创建资源，ID用Long类型
        pool.addResource(new Magazine(1L));
        pool.addResource(new OpticalDrive(2L));
        pool.addResource(new Tray(3L));
        pool.addResource(new Disc(4L));
        pool.addResource(new Flipper(5L));
        pool.addResource(new Ejector(6L));

        // 唯一机械手
        pool.addResource(new Manipulator(7L));

        pool.printStatus();

        // 查找可用的光驱资源
        Optional<SchedulableResource> drive = pool.findAvailableByCapability(Capability.BURN);
        drive.ifPresent(r -> System.out.println("找到可用光驱: " + r.getId()));

        // 机械手执行任务，状态设为 BUSY
        Optional<SchedulableResource> manipulator = pool.findAvailableByCapability(Capability.MANIPULATE);
        manipulator.ifPresent(r -> {
            System.out.println("机械手开始工作: " + r.getId());
            r.setStatus(ResourceStatus.BUSY);
        });

        pool.printStatus();
    }

}
