package org.dxy.cases.process.executor;

import org.dxy.domain.model.aggregate.process.Process;
import org.springframework.stereotype.Component;

/**
 * 移盘后的位置同步入口；具体位置更新由 MoveTaskHandler/领域服务完成。
 */
@Component
public class MovePositionService {

    public void apply(Process process) {
        // 位置更新已由 MoveTaskHandler 内的领域服务完成
    }
}
