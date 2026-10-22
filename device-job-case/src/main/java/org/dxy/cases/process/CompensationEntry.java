package org.dxy.cases.process;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 补偿日志条目：动作 + 完成时的上下文快照。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompensationEntry {

    /** 已完成的可补偿动作码。 */
    private String action;
    /** 完成时的上下文快照，供补偿动作读取。 */
    @Builder.Default
    private Map<String, Object> context = new HashMap<>();
    private LocalDateTime completedAt;
}
