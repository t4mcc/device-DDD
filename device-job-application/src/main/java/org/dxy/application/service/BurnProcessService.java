//package org.dxy.application.service;
//
//import com.google.common.eventbus.EventBus;
//import lombok.RequiredArgsConstructor;
//import org.dxy.domain.command.burn.*;
//import org.dxy.domain.event.DomainEvent;
//import org.dxy.domain.model.aggregate.Disc;
//import org.dxy.domain.model.aggregate.Drive;
//import org.dxy.domain.model.aggregate.Task;
//import org.dxy.domain.model.vo.id.TaskId;
//import org.dxy.domain.model.vo.id.DiscId;
//import org.dxy.domain.model.vo.id.DriveId;
//import org.dxy.domain.port.repository.DiscRepository;
//import org.dxy.domain.port.repository.DriveRepository;
//import org.dxy.domain.port.repository.TaskRepository;
//import org.dxy.type.event.device.*;
//import org.springframework.stereotype.Component;
//
//import java.util.List;
//
///**
// * 物理设备事件处理服务
// * 接收设备层事件，转为领域命令驱动 Task 状态机
// */
//@Component
//@RequiredArgsConstructor
//public class BurnProcessService {
//
//    private final EventBus eventBus;
//    private final TaskRepository taskRepository;
//    private final DiscRepository discRepository;
//    private final DriveRepository driveRepository;
//
//    // ================= 移盘 =================
//
//    public void on(DiscMoveSucceeded event) {
//        TaskId taskId = TaskId.of(event.taskId());
//        DiscId discId = DiscId.of(event.discId());
//        DriveId driveId = DriveId.of(event.driveId());
//
//        Task task = taskRepository.load(taskId);
//        Disc disc = discRepository.getById(discId);
//        Drive drive = driveRepository.getById(driveId);
//
//        task.handle(DiscMoveSucceededCommand.builder()
//                .taskId(taskId).discId(discId).driveId(driveId).build());
//        disc.moveIn(driveId);
//        drive.discInserted(discId);
//
//        taskRepository.save(task);
//        discRepository.update(disc);
//        driveRepository.update(drive);
//
//        publishEvents(task);
//    }
//
//    public void on(DiscMoveFailed event) {
//        TaskId taskId = TaskId.of(event.taskId());
//        DiscId discId = DiscId.of(event.discId());
//        DriveId driveId = DriveId.of(event.driveId());
//
//        Task task = taskRepository.load(taskId);
//        Drive drive = driveRepository.getById(driveId);
//
//        task.handle(DiscMoveFailedCommand.builder()
//                .taskId(taskId).discId(discId).driveId(driveId)
//                .errorCode(event.errorCode()).errorReason(event.errorMessage()).build());
//
//        taskRepository.save(task);
//        driveRepository.update(drive);
//
//        publishEvents(task);
//    }
//
//    // ================= 刻录 =================
//
//    public void on(BurnSucceeded event) {
//        TaskId taskId = TaskId.of(event.taskId());
//        DriveId driveId = DriveId.of(event.driveId());
//
//        Task task = taskRepository.load(taskId);
//        Drive drive = driveRepository.getById(driveId);
//
//        task.handle(BurnSucceededCommand.builder()
//                .taskId(taskId).discId(task.getDiscId()).driveId(driveId).build());
//        drive.completeBurning();
//
//        taskRepository.save(task);
//        driveRepository.update(drive);
//
//        publishEvents(task);
//    }
//
//    public void on(BurnFailed event) {
//        TaskId taskId = TaskId.of(event.taskId());
//        DriveId driveId = DriveId.of(event.driveId());
//
//        Task task = taskRepository.load(taskId);
//        Drive drive = driveRepository.getById(driveId);
//
//        task.handle(BurnFailedCommand.builder()
//                .taskId(taskId).discId(task.getDiscId()).driveId(driveId)
//                .errorCode(event.errorCode()).errorReason(event.errorMessage()).build());
//        drive.burnFailed(event.errorCode(), event.errorMessage());
//
//        taskRepository.save(task);
//        driveRepository.update(drive);
//
//        publishEvents(task);
//    }
//
//    // ================= 还盘 =================
//
//    public void on(DiscReturnSucceeded event) {
//        TaskId taskId = TaskId.of(event.taskId());
//        DiscId discId = DiscId.of(event.discId());
//
//        Task task = taskRepository.load(taskId);
//        Drive drive = driveRepository.getById(task.getDriveId());
//
//        task.handle(DiscReturnSucceededCommand.builder()
//                .taskId(taskId).discId(discId).driveId(task.getDriveId()).build());
//        drive.returnCompleted();
//
//        taskRepository.save(task);
//        driveRepository.update(drive);
//
//        publishEvents(task);
//    }
//
//    public void on(DiscReturnFailed event) {
//        TaskId taskId = TaskId.of(event.taskId());
//        DiscId discId = DiscId.of(event.discId());
//
//        Task task = taskRepository.load(taskId);
//        Drive drive = driveRepository.getById(task.getDriveId());
//
//        task.handle(DiscReturnFailedCommand.builder()
//                .taskId(taskId).discId(discId).driveId(task.getDriveId())
//                .errorCode(event.errorCode()).errorReason(event.errorMessage()).build());
//        drive.returnFailed(event.errorCode(), event.errorMessage());
//
//        taskRepository.save(task);
//        driveRepository.update(drive);
//
//        publishEvents(task);
//    }
//
//    private void publishEvents(Task task) {
//        List<DomainEvent> events = task.pullEvents();
//        if (!events.isEmpty()) {
//            eventBus.post(events);
//        }
//    }
//}
