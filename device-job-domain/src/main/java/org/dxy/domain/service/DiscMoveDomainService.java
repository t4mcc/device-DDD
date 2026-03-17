package org.dxy.domain.service;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.DiscAggregate;
import org.dxy.domain.model.aggregate.DriveAggregate;
import org.dxy.domain.model.aggregate.RobotAggregate;
import org.dxy.domain.model.aggregate.SlotAggregate;
import org.dxy.domain.model.vo.id.SlotId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.RobotRepository;
import org.dxy.domain.port.repository.SlotRepository;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.springframework.stereotype.Service;

/**
 * @ description: 光盘移动服务
 * @ author: dxy
 * @ createTime: 2026/3/12 21:02
 */

@Service
@RequiredArgsConstructor
public class DiscMoveDomainService {
    private final DiscRepository discRepository;
    private final DriveRepository driveRepository;
    private final RobotRepository robotRepository;
    private final SlotRepository slotRepository;


    public void moveDiscToDrive(DiscId discId, DriveId driveId) {

        DiscAggregate disc = discRepository.getById(discId);
        DriveAggregate drive = driveRepository.getById(driveId);

        SlotAggregate slot = slotRepository.getById(disc.currentSlot());
        SlotId slotId = slot.getSlotId();

        // 4. 获取可用机械手，领域选择逻辑，可能有排他性
        RobotAggregate robot = robotRepository.acquireAvailableRobot();

        // 校验光盘在盘位
        slot.checkDiscExists(discId);
        drive.checkIdle();

        // 机械手执行动作
        robot.moveDisc(slotId, driveId);

        // 更新抽片状态
        slot.removeDisc();
        drive.loadDisc(discId);
        disc.moveToDrive(driveId);
    }
}
