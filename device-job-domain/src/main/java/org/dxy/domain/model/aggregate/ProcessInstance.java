package org.dxy.domain.model.aggregate;


import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.dxy.domain.event.process.ProcessEvent;
import org.dxy.domain.model.vo.ProcessStatus;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 流程实例：Process Manager 的唯一状态来源。
 * <p>持久化到 process_instance；context 保存流程所需的业务键
 * （taskId/deviceId/discId/driveId/sourceLocation/homeLocation 等）。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessInstance extends Aggregate {

    /** 流程 ID */
    private Long processId;
    /** 流程定义标识，例如 MOVE。 */
    private String definitionKey;
    /** 当前业务状态（状态机位置）。 */
    private String currentState;
    /** 执行中的动作；非空表示动作结果未知（崩溃恢复时转人工）。 */
    private String inFlightAction;
    /** 流程生命周期状态。 */
    private ProcessStatus status;
    /** 业务上下文。 */
    @Builder.Default
    private Map<String, Object> context = new HashMap<>();
    private int retryCount;
    /** 定义允许的最大重试次数（启动时写入）。 */
    private int maxRetries;
    /** 是否已请求取消；在途动作完成后进入取消补偿。 */
    private boolean cancelRequested;
    private String lastError;
    /** 最近一次进展（转移/动作完成）时间。 */
    private LocalDateTime lastProgressAt;
    /** 流程截止时间；watchdog 超时后转人工。 */
    private LocalDateTime deadline;
    private LocalDateTime updateTime;

    /** 启动流程。 */
    public void start(String definitionKey, String initialState, int maxRetries, LocalDateTime deadline) {
        this.definitionKey = definitionKey;
        this.currentState = initialState;
        this.status = ProcessStatus.RUNNING;
        this.maxRetries = maxRetries;
        this.retryCount = 0;
        this.cancelRequested = false;
        this.lastError = null;
        this.lastProgressAt = LocalDateTime.now();
        this.deadline = deadline;
        addEvent(ProcessEvent.Started.builder().processId(processId).definitionKey(definitionKey).initialState(initialState).build());
    }

    /** 状态机推进。 */
    public void transitionTo(String nextState) {
        String previous = this.currentState;
        this.currentState = nextState;
        if (previous != null && !previous.equals(nextState)) {
            addEvent(ProcessEvent.StateTransitioned.builder().processId(processId).fromState(previous).toState(nextState).build());
        }
    }

    /** 派发外部动作，结果未知。 */
    public void dispatchAction(String action) {
        this.inFlightAction = action;
        addEvent(ProcessEvent.ActionDispatched.builder().processId(processId).action(action).build());
    }

    /** 确认动作完成。 */
    public void completeAction(String action, String result) {
        this.inFlightAction = null;
        this.retryCount = 0;
        addEvent(ProcessEvent.ActionCompleted.builder().processId(processId).action(action).result(result).build());
    }

    /** 记录一次可重试失败。 */
    public void incrementRetry() {
        this.retryCount++;
    }

    /** 重试耗尽，需要补偿或转人工。 */
    public void retryExhausted(String action) {
        addEvent(ProcessEvent.RetryExhausted.builder().processId(processId).action(action).retryCount(retryCount).build());
    }

    /** 请求取消；在途动作完成后进入取消流程。 */
    public void requestCancel(String reason) {
        this.cancelRequested = true;
        this.lastError = "CANCEL_REQUESTED: " + reason;
        addEvent(ProcessEvent.CancelRequested.builder().processId(processId).reason(reason).build());
    }

    /** 开始补偿。 */
    public void startCompensation(String reason) {
        addEvent(ProcessEvent.CompensationStarted.builder().processId(processId).reason(reason).build());
    }

    /** 转人工处理。 */
    public void requireManualIntervention(String reason) {
        this.status = ProcessStatus.MANUAL_REQUIRED;
        this.lastError = reason;
        addEvent(ProcessEvent.ManualInterventionRequired.builder().processId(processId).reason(reason).build());
    }

    /** 截止时间超时。 */
    public void deadlineExceeded(String reason) {
        addEvent(ProcessEvent.DeadlineExceeded.builder().processId(processId).reason(reason).build());
        requireManualIntervention(reason);
    }

    /** 流程成功完成。 */
    public void complete() {
        this.inFlightAction = null;
        this.currentState = "COMPLETED";
        this.status = ProcessStatus.COMPLETED;
        addEvent(ProcessEvent.Completed.builder().processId(processId).build());
    }

    /** 流程失败。 */
    public void fail(String errorCode, String reason) {
        this.status = ProcessStatus.FAILED;
        this.lastError = errorCode + ": " + reason;
        addEvent(ProcessEvent.Failed.builder().processId(processId).errorCode(errorCode).reason(reason).build());
    }

    /** 流程取消。 */
    public void cancel(String reason) {
        this.status = ProcessStatus.CANCELLED;
        this.cancelRequested = true;
        this.lastError = "CANCELLED: " + reason;
        addEvent(ProcessEvent.Cancelled.builder().processId(processId).reason(reason).build());
    }

    /** 恢复为运行中。 */
    public void resume() {
        this.status = ProcessStatus.RUNNING;
        touch();
    }

    /** 刷新最近进展时间。 */
    public void touch() {
        this.lastProgressAt = LocalDateTime.now();
    }
}
