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
    private String lastError;
    private LocalDateTime updateTime;
}
