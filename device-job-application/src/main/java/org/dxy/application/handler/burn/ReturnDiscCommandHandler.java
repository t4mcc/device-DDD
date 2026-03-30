package org.dxy.application.handler.burn;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandHandler;
import org.dxy.domain.command.task.ReturnDiscCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.task.DiscReturnFailedEvent;
import org.dxy.domain.event.task.DiscReturnedEvent;
import org.dxy.domain.model.aggregate.BurnTaskAggregate;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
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
 * @ description: 还盘命令处理器
 * @ author: dxy
 * @ createTime: 2026/3/16 23:10
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReturnDiscCommandHandler implements CommandHandler<ReturnDiscCommand> {

    private final BurnTaskRepository burnTaskRepository;
    private final EventBus eventBus;
    private final EventRepository eventRepository;
    private final RobotArmControl robotArmControl; // 设备层控制器

    @Transactional
    @Override
    public void handle(ReturnDiscCommand command) {
        TaskId taskId = command.taskId();
        DiscId discId = command.discId();
        DriveId driveId = command.driveId();

        // 1️⃣ 加载聚合
        BurnTaskAggregate aggregate = burnTaskRepository.findById(taskId)
                .orElseThrow(() -> new IllegalStateException("任务不存在: " + taskId));

        try {
            // 2️⃣ 推进聚合状态到还盘中
            aggregate.startReturningDisc();
            burnTaskRepository.save(aggregate);

            // 3️⃣ 调用设备执行还盘动作
            DeviceResult result = robotArmControl.returnDisc(discId, driveId);

            // 4️⃣ 根据设备结果推进聚合并发布事件
            if (result.isSuccess()) {
                aggregate.completeReturningDisc(); // step -> DISC_RETURNED
                burnTaskRepository.save(aggregate);

                // 发布还盘完成事件
                DiscReturnedEvent event = DiscReturnedEvent.builder()
                        .taskId(taskId)
                        .discId(discId)
                        .driveId(driveId)
                        .build();

                eventBus.post(event);
                eventRepository.save(List.of(event));

                log.info("任务 {} 光盘已还盘成功", taskId);

            } else {
                // 推进聚合失败状态
                aggregate.failReturningDisc(result.getMessage());
                burnTaskRepository.save(aggregate);

                DiscReturnFailedEvent event = DiscReturnFailedEvent.builder()
                        .taskId(taskId)
                        .discId(discId)
                        .driveId(driveId)
                        .reason(result.getMessage())
                        .errorCode(result.getErrorCode())
                        .build();

                eventBus.post(event);
                eventRepository.save(List.of(event));

                log.error("任务 {} 光盘还盘失败: {}", taskId, result.getMessage());
            }

        } catch (Exception e) {
            // 捕获异常，推进失败状态并发布事件
            aggregate.failReturningDisc(e.getMessage());
            burnTaskRepository.save(aggregate);

            DiscReturnFailedEvent event = DiscReturnFailedEvent.builder()
                    .taskId(taskId)
                    .discId(discId)
                    .driveId(driveId)
                    .reason("Exception: " + e.getMessage())
                    .errorCode("DEVICE_EXCEPTION")
                    .build();

            eventBus.post(event);
            eventRepository.save(List.of(event));

            log.error("任务 {} 光盘还盘异常", taskId, e);
        }
    }
}