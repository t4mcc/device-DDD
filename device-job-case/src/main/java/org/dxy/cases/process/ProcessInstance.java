package org.dxy.cases.process;

import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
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
public class ProcessInstance {

    /** 流程 ID（当前等于 taskId）。 */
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
    /** 已完成的可补偿动作（LIFO 执行）。 */
    @Builder.Default
    private List<CompensationEntry> compensationLog = new ArrayList<>();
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
}
