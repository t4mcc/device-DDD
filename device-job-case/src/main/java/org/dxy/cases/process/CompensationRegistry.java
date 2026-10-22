package org.dxy.cases.process;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 补偿动作注册表：动作码 → 补偿实现。
 * <p>由各流程的补偿注册器在启动时填充；CompensationPolicy 只按动作码查找。</p>
 */
@Component
public class CompensationRegistry {

    private final Map<String, CompensationAction> actions = new ConcurrentHashMap<>();

    public void register(String action, CompensationAction compensation) {
        if (action != null && compensation != null) {
            actions.put(action, compensation);
        }
    }

    public Optional<CompensationAction> find(String action) {
        return action == null ? Optional.empty() : Optional.ofNullable(actions.get(action));
    }
}
