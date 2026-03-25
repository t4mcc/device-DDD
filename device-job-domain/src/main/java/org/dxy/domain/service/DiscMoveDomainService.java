package org.dxy.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.DiscAggregate;
import org.dxy.domain.model.aggregate.DriveAggregate;
import org.dxy.domain.model.aggregate.RobotAggregate;
import org.dxy.domain.model.aggregate.SlotAggregate;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.SlotId;
import org.dxy.domain.port.RobotArmControl;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.RobotRepository;
import org.dxy.domain.port.repository.SlotRepository;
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
    private final RobotRepository robotRepository;
    private final SlotRepository slotRepository;
    private final RobotArmControl robotArmControl;



    public List<DomainEvent> autoMoveDiscToDriveWithTask(TaskId taskId){
        // 找空白光盘
        DiscAggregate disc = discRepository.findBlankDisc();
        if (disc == null) {
            throw new IllegalArgumentException("没有可用的空白光盘");
        }

        // 找空白光驱
        DriveAggregate drive = driveRepository.findIdleDrive();
        if (drive == null) {
            throw new IllegalArgumentException("没有空闲光驱");
        }

        return moveDiscToDriveSpecifiedWithTask(disc.getDiscId(), drive.getDriveId(), taskId);
    }


    public List<DomainEvent> moveDiscToDriveSpecifiedWithTask(DiscId discId, DriveId driveId, TaskId taskId) {

        // 1️⃣ 加载聚合
        DiscAggregate disc = discRepository.getById(discId);
        DriveAggregate drive = driveRepository.getById(driveId);
        SlotAggregate slot = slotRepository.getById(disc.currentSlot());
        RobotAggregate robot = robotRepository.acquireAvailableRobot();

        SlotId slotId = slot.getSlotId();

        // 2️⃣ 领域校验（必须在设备操作前）
        validateBeforeMove(discId, drive, slot);

//        // 3️⃣ 执行设备操作（外部系统）
//        DeviceResult result = robotArmControl.placeDiscToDrive(discId, driveId);
//
//        // 4️⃣ 处理结果
//        if (!result.isSuccess()) {
//            return handleMoveFailed(discId, driveId, result);
//        }

        // 5️⃣ 更新领域状态
        return applyMoveSuccess(disc, drive, slot, robot, slotId, driveId, taskId);
    }

    private void validateBeforeMove(DiscId discId, DriveAggregate drive, SlotAggregate slot) {
        slot.checkDiscExists(discId);
        drive.checkIdle();
    }

    private List<DomainEvent> applyMoveSuccess(
            DiscAggregate disc,
            DriveAggregate drive,
            SlotAggregate slot,
            RobotAggregate robot,
            SlotId slotId,
            DriveId driveId,
            TaskId taskId) {

        // 给机械手分配任务
        robot.assignTask(taskId);
        robot.startMoveDisc(disc.getDiscId(), driveId);
//        robot.moveDisc(disc.getDiscId(), driveId);
//        slot.removeDisc();
//        drive.loadDisc(disc.getDiscId());
//        disc.moveToDrive(driveId);

        return robot.getDomainEvents();
    }

    private List<DomainEvent> handleMoveFailed(DiscId discId, DriveId driveId, DeviceResult result) {

        // 记录日志
        log.error("移盘失败 discId={}, driveId={}, reason={}",
                discId, driveId, result.getMessage());

        // 👉 可扩展点（非常重要）：
        // - 标记任务失败
        // - 释放robot锁
        // - 进入重试队列
        // - 发送事件（MQ / Redis）

        throw new IllegalArgumentException("机械手移盘失败：" + result.getMessage());
    }




}
