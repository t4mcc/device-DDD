package org.dxy.cases.process;

/**
 * 流程定义：状态机 + 动作执行。
 * <p>只描述"状态如何转移、动作如何执行"，不负责持久化与补偿。</p>
 */
public interface ProcessDefinition {

    /** 定义标识，持久化到 process_instance.definition_key。 */
    String key();

    /** 初始状态码。 */
    String initialState();

    /**
     * 根据当前状态与完成事件类型计算下一状态。
     *
     * @return 下一状态；返回 null 表示事件不匹配，忽略
     */
    String nextState(String currentState, String eventType);

    /**
     * 当前状态应执行的动作码。
     *
     * @return 动作码；返回 null 表示流程可以结束
     */
    String actionFor(String currentState, ProcessContext context);

    boolean isTerminal(String currentState);

    /** 该动作执行后流程直接完成（无需等待完成事件）。 */
    boolean isCompletionAction(String action);

    /** 该动作成功后是否写入补偿日志。 */
    boolean isCompensable(String action);

    /** 执行动作；动作内部通过领域事件驱动后续推进。 */
    void execute(String action, ProcessContext context);
}
