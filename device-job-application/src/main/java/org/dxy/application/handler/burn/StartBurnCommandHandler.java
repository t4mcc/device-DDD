package org.dxy.application.handler.burn;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandHandler;
import org.dxy.domain.command.task.StartBurnCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.task.BurnFailedEvent;
import org.dxy.domain.model.aggregate.BurnTaskAggregate;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.port.repository.EventRepository;
import org.dxy.domain.repository.BurnTaskRepository;
import org.dxy.domain.service.BurnService;
import org.dxy.type.constant.TaskStatus;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/30 21:58
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StartBurnCommandHandler implements CommandHandler<StartBurnCommand> {

    private final BurnTaskRepository burnTaskRepository;
    private final BurnService burnService; // 设备层或刻录服务
    private final EventBus eventBus;
    private final EventRepository eventRepository;

    @Override
    public void handle(StartBurnCommand command) {
        TaskId taskId = command.taskId();

        // 1️⃣ 加载聚合，保证业务一致性
        BurnTaskAggregate aggregate = burnTaskRepository.findById(taskId)
                .orElseThrow(() -> new IllegalStateException("任务不存在: " + taskId));

        // 2️⃣ 状态检查
        if (aggregate.getTaskStatus() != TaskStatus.DISC_READY) {
            log.warn("任务 {} 状态不允许开始刻录: {}", taskId, aggregate.getTaskStatus());
            return;
        }

        // 3️⃣ 推进聚合状态
        aggregate.startBurning(); // 可以在聚合里实现业务规则
        burnTaskRepository.save(aggregate);

        log.info("任务 {} 开始刻录...", taskId);

        try {
            DeviceResult result = burnService.burnDisc(aggregate.getDiscId(), aggregate.getDriveId());

            if (result.isSuccess()) {
                aggregate.completeBurning();
            } else {
                aggregate.failBurning(result.getMessage());
            }

            // 取出聚合事件
            List<DomainEvent> events = aggregate.pullDomainEvents();
            burnTaskRepository.save(aggregate); // 保存状态

            // 事务提交后发布事件
            List<DomainEvent> eventsCopy = new ArrayList<>(events);
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    eventsCopy.forEach(eventBus::post);
                    eventRepository.save(eventsCopy); // 可选
                }
            });

        } catch (Exception e) {
            aggregate.failBurning(e.getMessage());
            burnTaskRepository.save(aggregate);

            eventBus.post(
                    BurnFailedEvent.builder()
                            .taskId(taskId)
                            .discId(aggregate.getDiscId())
                            .driveId(aggregate.getDriveId())
                            .reason("Exception: " + e.getMessage())
                            .build()
            );

            log.error("任务 {} 刻录异常", taskId, e);
        }
    }
}
