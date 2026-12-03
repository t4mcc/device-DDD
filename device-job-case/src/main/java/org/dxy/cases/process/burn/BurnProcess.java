package org.dxy.cases.process.burn;

import lombok.RequiredArgsConstructor;


import org.dxy.domain.model.aggregate.Task;
import org.springframework.stereotype.Component;

/**
 * 刻录结果阶段：执行刻录并回写结果。
 */
@Component
@RequiredArgsConstructor
public class BurnProcess {

    private final BurnProcessActions actions;

    public void execute(Task task) {
        actions.execute(task);    }
}
