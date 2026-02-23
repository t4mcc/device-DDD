package org.dxy.domain.model.aggregate;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.*;
import org.dxy.domain.command.task.*;
import org.dxy.domain.constant.TaskStatus;
import org.dxy.domain.constant.TaskType;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.task.*;
import org.dxy.domain.model.vo.ResourceId;
import org.dxy.domain.model.vo.TaskId;

import java.util.ArrayList;
import java.util.List;

/**
 * @ description: 任务聚合根
 * @ author: dxy
 * @ createTime: 2026/1/24 23:37
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskAggregate {
    private TaskId id;
    private String taskName;
    private String taskDescription;
    private TaskType taskType;
    private TaskStatus status;
    private ResourceId assignedResourceId;
    private String result;
    private String errorMessage;
    private String errorCode;
    private Integer retryCount = 0;
    private Integer maxRetryCount = 3;
    
    // 领域事件列表
    @JsonIgnore
    private List<DomainEvent> domainEvents = new ArrayList<>();

    
    /**
     * 创建任务
     */
    public static TaskAggregate create(TaskId taskId , CreateTaskCommand command) {
        TaskAggregate taskAggregate = new TaskAggregate();
        taskAggregate.id = taskId;
        taskAggregate.taskName = command.taskName();
        taskAggregate.taskDescription = command.taskDescription();
        taskAggregate.taskType = command.taskType();
        taskAggregate.status = TaskStatus.CREATED;


        // 发布任务创建事件
        taskAggregate.addDomainEvent(TaskCreatedEvent.builder()
                .taskId(taskAggregate.id)
                .taskName(command.taskName())
                .taskType(command.taskType())
                .build());
        
        return taskAggregate;
    }
    
    /**
     * 调度任务 - 进入调度队列
     */
    public void schedule(ScheduleTaskCommand command) {
        if (status != TaskStatus.CREATED && status != TaskStatus.WAITING) {
            throw new IllegalStateException("只有 CREATED 或 WAITING 状态的任务才能被调度，当前状态：" + status);
        }
        this.status = TaskStatus.READY;
        
        // 发布任务调度事件
        addDomainEvent(TaskScheduledEvent.builder()
                .taskId(this.id)
                .priority(command.priority())
                .build());
    }
    
    /**
     * 分配资源给任务
     */
    public void assignResource(AssignTaskCommand command) {
        if (status != TaskStatus.READY) {
            throw new IllegalStateException("只有 READY 状态的任务才能分配资源，当前状态：" + status);
        }
        this.assignedResourceId = command.resourceId();
        
        // 发布任务分配事件
        addDomainEvent(TaskAssignedEvent.builder()
                .taskId(this.id)
                .resourceId(command.resourceId())
                .build());
    }

    /**
     * 开始执行任务（由调度器调用）
     */
    public void start(StartTaskCommand command) {
        if (status != TaskStatus.READY || assignedResourceId == null) {
            throw new IllegalStateException("任务状态不是 READY 或未分配资源，不能开始执行，当前状态：" + status);
        }
        this.status = TaskStatus.RUNNING;
        
        // 发布任务启动事件
        addDomainEvent(TaskStartedEvent.builder()
                .taskId(this.id)
                .build());
    }

    /**
     * 标记任务完成
     */
    public void complete(FinishTaskCommand command) {
        if (status != TaskStatus.RUNNING) {
            throw new IllegalStateException("只有 RUNNING 状态的任务才能完成，当前状态：" + status);
        }
        this.status = TaskStatus.COMPLETED;
        this.result = command.result();
        
        // 发布任务完成事件
        addDomainEvent(TaskFinishedEvent.builder()
                .taskId(this.id)
                .result(command.result())
                .build());
    }

    /**
     * 标记任务失败
     */
    public void fail(FailTaskCommand command) {
        if (status != TaskStatus.RUNNING) {
            throw new IllegalStateException("只有 RUNNING 状态的任务才能失败，当前状态：" + status);
        }
        this.status = TaskStatus.FAILED;
        this.errorMessage = command.errorMessage();
        this.errorCode = command.errorCode();
        
        // 发布任务失败事件
        addDomainEvent(TaskFailedEvent.builder()
                .taskId(this.id)
                .errorMessage(command.errorMessage())
                .errorCode(command.errorCode())
                .build());
    }
    
    /**
     * 请求重试失败的任务
     */
    public void requestRetry(RequestTaskRetryCommand command) {
        if (status != TaskStatus.FAILED) {
            throw new IllegalStateException("只有 FAILED 状态的任务才能请求重试，当前状态：" + status);
        }
        if (retryCount >= this.maxRetryCount) {
            throw new IllegalStateException("任务重试次数已达上限：" + this.maxRetryCount);
        }
        
        this.maxRetryCount = command.maxRetryCount() != null ? command.maxRetryCount() : this.maxRetryCount;
        this.retryCount++;
        this.status = TaskStatus.READY; // 重新进入可调度状态
        
        // 发布任务重试请求事件
        addDomainEvent(TaskRetryRequestedEvent.builder()
                .taskId(this.id)
                .retryReason(command.retryReason())
                .maxRetryCount(this.maxRetryCount)
                .build());
    }

    /**
     * 标记任务进入等待资源状态
     */
    public void markWaiting() {
        if (status != TaskStatus.CREATED && status != TaskStatus.READY) {
            throw new IllegalStateException("当前状态不能进入 WAITING：" + status);
        }
        this.status = TaskStatus.WAITING;
    }

    /**
     * 取消任务
     */
    public void cancel(CancelTaskCommand command) {
        if (status == TaskStatus.COMPLETED) {
            throw new IllegalStateException("已完成任务不能取消");
        }
        if (status == TaskStatus.CANCELED) {
            throw new IllegalStateException("任务已经被取消");
        }
        
        this.status = TaskStatus.CANCELED;
        
        // 发布任务取消事件
        addDomainEvent(TaskCancelledEvent.builder()
                .taskId(this.id)
                .cancelReason(command.cancelReason())
                .build());
    }
    
//    /**
//     * 本任务需要的资源
//     * TODO: 后续可以根据任务类型 / 光盘类型 / 副本数 / RAID 策略 动态计算
//     */
//    public ResourceRequirement requiredResources() {
////        return new ResourceRequirement(1, 1, 1);
//    }
    
    /**
     * 添加领域事件
     */
    private void addDomainEvent(DomainEvent event) {
        this.domainEvents.add(event);
    }
    
    /**
     * 获取并清空领域事件
     */
    public List<DomainEvent> pullDomainEvents() {
        List<DomainEvent> events = new ArrayList<>(this.domainEvents);
        this.domainEvents.clear();
        return events;
    }
    
    /**
     * 清空领域事件
     */
    public void clearDomainEvents() {
        this.domainEvents.clear();
    }

}
