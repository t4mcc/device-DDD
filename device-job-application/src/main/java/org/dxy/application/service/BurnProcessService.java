package org.dxy.application.service;



import lombok.RequiredArgsConstructor;
import com.google.common.eventbus.EventBus;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.BurnTask;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.type.event.device.*;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/4/23 0:18
 */
@Component
@RequiredArgsConstructor
public class BurnProcessService {
    private final EventBus eventBus;
    private final TaskRepository taskRepository;

    // ================= 1️⃣ 移盘成功 =================

    public void on(DiscMoveSucceeded event) {

        BurnTask task = taskRepository.getById(TaskId.of(event.taskId()));

        task.onDiscMovedIn();

        taskRepository.save(task);

        List<DomainEvent> events = task.pullDomainEvents();
        events.forEach(eventBus::post);
    }

    // ================= 2️⃣ 刻录成功 =================

    public void on(BurnSucceeded event) {

        BurnTask task = taskRepository.getById(TaskId.of(event.taskId()));

        task.onBurnCompleted();

        taskRepository.save(task);

        List<DomainEvent> events = task.pullDomainEvents();
        events.forEach(eventBus::post);
    }

    // ================= 3️⃣ 还盘成功 =================

    public void on(DiscReturnSucceeded event) {

        BurnTask task = taskRepository.getById(TaskId.of(event.taskId()));

        task.onReturnCompleted();

        taskRepository.save(task);

        List<DomainEvent> events = task.pullDomainEvents();
        events.forEach(eventBus::post);
    }

    // ================= 4️⃣ 失败统一处理 =================

    public void on(DiscMoveFailed event) {

        BurnTask task = taskRepository.getById(TaskId.of(event.taskId()));

        task.fail(event.errorMessage());

        taskRepository.save(task);

        List<DomainEvent> events = task.pullDomainEvents();
        events.forEach(eventBus::post);
    }

    public void on(BurnFailed event) {

        BurnTask task = taskRepository.getById(TaskId.of(event.taskId()));

        task.fail(event.errorMessage());

        taskRepository.save(task);

        List<DomainEvent> events = task.pullDomainEvents();
        events.forEach(eventBus::post);
    }

    public void on(DiscReturnFailed event) {

        BurnTask task = taskRepository.getById(TaskId.of(event.taskId()));

        task.fail(event.errorMessage());

        taskRepository.save(task);

        List<DomainEvent> events = task.pullDomainEvents();
        events.forEach(eventBus::post);
    }
}