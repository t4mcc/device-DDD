package org.dxy.application.handler.burn;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandHandler;
import org.dxy.domain.command.task.MoveDiscCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.BurnTaskAggregate;
import org.dxy.domain.port.RobotArmControl;
import org.dxy.domain.port.repository.EventRepository;
import org.dxy.domain.repository.BurnTaskRepository;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;

/**
 * @ description: 移盘命令处理器
 * @ author: dxy
 * @ createTime: 2026/3/16 23:06
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MoveDiscCommandHandler implements CommandHandler<MoveDiscCommand> {

    private final BurnTaskRepository burnTaskRepository;
    private final EventBus eventBus;
    private final EventRepository eventRepository;
    private final RobotArmControl robotArmControl;


    @Transactional
    @Override
    public void handle(MoveDiscCommand command) {
        // 1️⃣ 获取任务聚合
        BurnTaskAggregate burnTaskAggregate = burnTaskRepository.findById(command.taskId())
                .orElseThrow(() -> new IllegalArgumentException("刻录任务不存在: " + command.taskId()));

        // 2️⃣ 执行物理动作（机械手搬盘） —— 不在事务中
        DeviceResult result = robotArmControl.placeDiscToDrive(command.discId(), command.driveId());

        if (!result.isSuccess()) {
            // 失败处理：记录日志/更新任务状态/触发重试
            log.error("机械手搬盘失败，taskId={} discId={} driveId={}，错误码={}，信息={}",
                    command.taskId(), command.discId(), command.driveId(),
                    result.getErrorCode(), result.getMessage());

            burnTaskAggregate.markFailed(result.getErrorCode(), result.getMessage());
            burnTaskRepository.save(burnTaskAggregate); // 可以记录失败状态
            return; // 停止后续动作
        }

        // 3️⃣ 成功后更新聚合状态
        burnTaskAggregate.moveDisc(); // 聚合内只管理业务状态
        burnTaskRepository.save(burnTaskAggregate);

        // 4️⃣ 发布事件
        postDomainEvents(burnTaskAggregate);
    }

    /**
     * 拉取聚合事件，事务提交后统一发布并持久化
     */
    private void postDomainEvents(BurnTaskAggregate aggregate) {
        List<DomainEvent> events = aggregate.pullDomainEvents();
        if (events.isEmpty()) return;

        List<DomainEvent> eventsCopy = new ArrayList<>(events);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                eventsCopy.forEach(eventBus::post);
                eventRepository.save(eventsCopy);
            }
        });
    }
}